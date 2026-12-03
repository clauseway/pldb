package org.clauseway.pldb.relations.literals;

// ABOUTME: The body of an aggregating literal's generated rule: the full literal's rows read complete,
// ABOUTME: grouped by the group columns, each aggregated column made into one value per group.

import static org.clauseway.logic.constraints.Constraints.unify;
import static org.clauseway.logic.unification.terms.LVal.lval;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import org.clauseway.functional.Nothing;
import org.clauseway.functional.fibers.Cont;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.logic.goals.Exhaustion;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.solving.Answer;
import org.clauseway.logic.unification.terms.Reified;
import org.clauseway.logic.unification.terms.Term;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.relations.markers.Aggregating;
import org.clauseway.pldb.relations.Answers;
import org.clauseway.pldb.relations.Relation;

/**
 * An aggregated call is a call of a generated rule. Its head is the
 * group columns and one result per aggregation marker; its body is this
 * goal. The body waits until the full relation is complete — one more
 * row changes an aggregation's result. An {@code ignored()} column is a column that
 * is not a group column: it keeps two rows apart for the aggregation and
 * has no place in the head.
 *
 * <p>The aggregated literal is held as such, with the role of each
 * column beside it, so what the call reads stays visible to whoever asks.
 */
final class Grouping implements Goal {

	private final Literal<?> aggregated;
	private final GeneratedHead head;
	private final List<Integer> groupByPositions;
	private final List<HeadValue> headValues;

	/** The aggregated literal and the head its call generates, which holds the role of each of its columns. */
	Grouping(Literal<?> aggregated, GeneratedHead head) {
		List<Role> roles = head.roles;
		this.aggregated = aggregated;
		this.head = head;
		this.groupByPositions = IntStream.range(0, roles.size())
				.filter(position -> roles.get(position).isGroup())
				.boxed()
				.collect(Collectors.toList());
		this.headValues = IntStream.range(0, roles.size())
				.mapToObj(position -> headValue(position, roles.get(position)))
				.filter(Optional::isPresent)
				.map(Optional::get)
				.collect(Collectors.toList());
	}

	private static Optional<HeadValue> headValue(int position, Role role) {
		if (role.isGroup()) {
			return Optional.of(new GroupValue(position));
		}
		return role.aggregation().map(marker -> new Aggregated<>(position, marker));
	}

	/**
	 * The aggregated literal is read as the goal it is, as a search of its
	 * own, and the aggregation starts when that search is exhausted, which
	 * is when no more rows can come.
	 */
	@Override
	public Cont<Knowledge, Nothing> apply(Knowledge s) {
		Unifiable<Tuple> row = lval(Tuple.ofAll(aggregated.getArgs().map(Unifiable::getObjectTerm).toJavaArray()));
		Cont<Answer<Relation>, Nothing> rows = aggregated.apply(s)
				.flatMap(given -> k -> Answer.capture(aggregated.getRelation(), given, row).flatMap(k));
		return k -> Exhaustion.collected("aggregation over " + aggregated.getRelation().getName(), rows)
				.flatMap(answers -> aggregate(answers).apply(s).apply(k));
	}

	/** One row per group: the head unified with the group's values and each aggregation over the group. */
	private Goal aggregate(Collection<Answer<Relation>> answers) {
		Map<GroupKey, List<FullRow>> groups = answers.stream()
				.map(this::holding)
				.map(Answer::getReified)
				// a rule's table gives each row once; a source or a producer is read with no
				// table in between and may give a row twice
				.distinct()
				.map(FullRow::of)
				.collect(Collectors.groupingBy(this::keyOf, LinkedHashMap::new, Collectors.toList()));
		Unifiable<Tuple> headArgs = lval(Tuple.ofAll(head.args.map(Unifiable::getObjectTerm).toJavaArray()));
		return groups.values().stream()
				.<Goal> map(group -> unify(headArgs, headRow(group)))
				.reduce(Goal::or)
				.orElseGet(Goal::failure);
	}

	/**
	 * An aggregation needs each row whole and holding: a column with no
	 * value has nothing to group by or to aggregate, and a row that holds
	 * only under a condition is neither in its group nor out of it.
	 */
	private Answer<Relation> holding(Answer<Relation> answer) {
		String full = aggregated.getRelation().getName();
		List<Term<Object>> cells = Answers.positions(answer.getReified());
		IntStream.range(0, cells.size())
				.filter(position -> !cells.get(position).isVal())
				.mapToObj(position -> aggregated.getRelation().getProperties()[position].getName())
				.findFirst()
				.ifPresent(column -> {
					throw new IllegalStateException("aggregation over " + full + ": column '" + column
							+ "' has no value in the row " + answer.getReified()
							+ " — an aggregation reads rows whose every column holds a value");
				});
		if (!answer.getCondition().isUnconditional()) {
			throw new IllegalStateException("aggregation over " + full + ": the row " + answer.getReified()
					+ " holds only under a condition (" + answer.getCondition()
					+ ") — an aggregation reads rows that hold");
		}
		return answer;
	}

	private GroupKey keyOf(FullRow row) {
		return new GroupKey(groupByPositions.stream().map(row::valueAt).collect(Collectors.toList()));
	}

	/** A group's row in the shape of the head: for each head column, the group's value or the aggregation's result. */
	private Unifiable<Tuple> headRow(List<FullRow> grouped) {
		return lval(Tuple.ofAll(headValues.stream()
				.map(headValue -> headValue.over(grouped))
				.map(value -> lval(value).getObjectTerm())
				.toArray()));
	}

	/** The values of one row of the full relation, by the position of their column. */
	@RequiredArgsConstructor
	private static final class FullRow {
		private final List<Object> values;

		static FullRow of(Reified<?> image) {
			return new FullRow(Answers.values(image));
		}

		Object valueAt(int position) {
			return values.get(position);
		}
	}

	/** The values of a row's group columns: two rows with equal keys are one group. */
	@EqualsAndHashCode
	@RequiredArgsConstructor
	private static final class GroupKey {
		private final List<Object> values;
	}

	/** What one column of the head holds for a group of rows. A group is never empty. */
	private interface HeadValue {
		Object over(List<FullRow> grouped);
	}

	/** A group column: every row of the group has the same value there. */
	@RequiredArgsConstructor
	private static final class GroupValue implements HeadValue {
		private final int position;

		@Override
		public Object over(List<FullRow> grouped) {
			return grouped.get(0).valueAt(position);
		}
	}

	/** A column that holds an aggregation marker: where it stands, and what the marker asks for. */
	@RequiredArgsConstructor
	private static final class Aggregated<T, R> implements HeadValue {
		private final int position;
		private final Aggregating<T, R> marker;

		/** The aggregation over this column's values in the rows of one group. */
		@Override
		@SuppressWarnings("unchecked")
		public R over(List<FullRow> grouped) {
			Stream<T> values = grouped.stream().map(row -> (T) row.valueAt(position));
			return values.collect(marker.getAggregation().collector());
		}
	}
}
