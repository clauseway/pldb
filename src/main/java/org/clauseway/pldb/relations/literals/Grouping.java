package org.clauseway.pldb.relations.literals;

// ABOUTME: The body of an aggregating literal's generated rule: the full literal's rows read complete,
// ABOUTME: grouped by the group columns, each aggregated column made into one value per group.

import static org.clauseway.logic.constraints.Constraints.unify;
import static org.clauseway.logic.unification.terms.LVal.lval;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.clauseway.functional.Nothing;
import org.clauseway.functional.fibers.Cont;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.solving.Answer;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.relations.Aggregating;
import org.clauseway.pldb.relations.Aggregation;
import org.clauseway.pldb.relations.Answers;
import org.clauseway.pldb.relations.Property;
import org.clauseway.pldb.relations.Relation;
import org.clauseway.pldb.relations.RelationN;
import org.clauseway.vavr.collection.Array;

/**
 * An aggregated call is a call of a generated rule. Its head is the
 * group columns and one result per aggregation marker; its body is this
 * goal. The body waits until the full relation is complete — one more
 * row changes an aggregation's result — so it reads the full literal's
 * production to the seal. An {@code ignored()} column is a column that
 * is not a group column: it keeps two rows apart for the aggregation and
 * has no place in the head.
 *
 * <p>The full literal is held as such, with the role of each column
 * beside it, so what the call reads stays visible to whoever asks.
 */
final class Grouping<L extends Literal<?> & Producing> implements Goal {

	private final L full;
	private final List<Optional<Aggregating<?, ?>>> aggregated;
	private final List<Integer> groups;
	private final Relation relation;

	Grouping(String namespace, L full, List<Boolean> ignored, List<Optional<Aggregating<?, ?>>> aggregated) {
		this.full = full;
		this.aggregated = aggregated;
		this.groups = IntStream.range(0, aggregated.size())
				.filter(i -> !ignored.get(i) && !aggregated.get(i).isPresent())
				.boxed()
				.collect(Collectors.toList());
		this.relation = RelationN.of(namespace, full.getRelation().getName() + "[" + headNames() + "]",
				headColumns().toArray(Property<?>[]::new));
	}

	/** The generated relation: the full relation's name with the head it is aggregated to. */
	Relation relation() {
		return relation;
	}

	/** The head of the generated rule: the group columns' arguments, then each marker's result. */
	Array<Unifiable<?>> args() {
		return Array.ofAll(Stream.concat(
				groups.stream().map(full.getArgs()::get),
				markers().map(Aggregating::getResult)).collect(Collectors.toList()));
	}

	@Override
	public Cont<Knowledge, Nothing> apply(Knowledge s) {
		return Lookup.of(full, (probe, anchor) -> st -> k -> full.producer(st)
				.drained("Aggregation", probe)
				.flatMap(answers -> rows(answers).apply(st).apply(k))).apply(s);
	}

	/** One row per group: the group's values and each aggregation over the group's rows. */
	private Goal rows(Collection<Answer<Relation>> answers) {
		Unifiable<Tuple> head = lval(Tuple.ofAll(args().map(Unifiable::getObjectTerm).toJavaArray()));
		return answers.stream()
				.map(Answer::getReified)
				.distinct()
				.map(Answers::values)
				.collect(Collectors.groupingBy(this::groupOf, LinkedHashMap::new, Collectors.toList()))
				.entrySet().stream()
				.map(group -> unify(head, image(group.getKey(), group.getValue())))
				.map(Goal.class::cast)
				.reduce(Goal::or)
				.orElseGet(Goal::failure);
	}

	private List<Object> groupOf(List<Object> row) {
		return groups.stream().map(row::get).collect(Collectors.toList());
	}

	/** A group's row in the shape of the head: its values, then each aggregation's result. */
	private Unifiable<Tuple> image(List<Object> group, List<List<Object>> rows) {
		return lval(Tuple.ofAll(Stream.concat(
						group.stream(),
						positions().map(position -> result(aggregated.get(position).get(), position, rows)))
				.map(value -> lval(value).getObjectTerm())
				.toArray()));
	}

	@SuppressWarnings("unchecked")
	private static <T, R> R result(Aggregating<T, R> marker, int position, List<List<Object>> rows) {
		return rows.stream()
				.map(row -> (T) row.get(position))
				.collect(marker.getAggregation().collector());
	}

	/** The positions of the aggregated columns in the full relation. */
	private Stream<Integer> positions() {
		return IntStream.range(0, aggregated.size()).filter(i -> aggregated.get(i).isPresent()).boxed();
	}

	private Stream<Aggregating<?, ?>> markers() {
		return positions().map(position -> aggregated.get(position).get());
	}

	private Stream<Property<?>> headColumns() {
		Property<?>[] columns = full.getRelation().getProperties();
		return Stream.concat(
				groups.stream().map(position -> columns[position]),
				positions().map(position -> Property.of(aggregationName(position))));
	}

	private String headNames() {
		return headColumns().map(Property::getName).collect(Collectors.joining(","));
	}

	private String aggregationName(int position) {
		Aggregation<?, ?> aggregation = aggregated.get(position).get().getAggregation();
		return aggregation.name() + "(" + full.getRelation().getProperties()[position].getName() + ")";
	}
}
