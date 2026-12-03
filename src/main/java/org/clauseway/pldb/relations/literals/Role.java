package org.clauseway.pldb.relations.literals;

// ABOUTME: What a call asks of one column of its relation, read from the value the caller put there:
// ABOUTME: group by it, ignore it, keep only the rows where it holds a value, or aggregate it.

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.clauseway.logic.unification.MiniKanren;
import org.clauseway.logic.unification.structures.LOption;
import org.clauseway.logic.unification.terms.Term;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.relations.markers.Aggregating;
import org.clauseway.pldb.relations.markers.Ignored;
import org.clauseway.pldb.relations.markers.Owner;
import org.clauseway.pldb.relations.Property;

/**
 * A column has one of four roles in a call:
 * <ul>
 * <li>it holds a variable or a value: a group column, which stays in the head;</li>
 * <li>it holds {@code ignored()}: ignored, with no place in the head;</li>
 * <li>it holds {@code some(ignored())}: ignored where it holds a value, so the rows with none
 * are left out;</li>
 * <li>it holds an aggregation marker: aggregated, and the result takes its place in the head.</li>
 * </ul>
 * An aggregation marker whose result is {@code ignored()} is an ignored column: an aggregation
 * nobody reads asks only whether the group has a row, which is what an ignored column asks.
 */
abstract class Role {

	/**
	 * The markers in the value of the relation's column are claimed for the owner. The first
	 * owner a marker is written for keeps it: a later claim changes nothing.
	 */
	static void claim(Owner owner, String relation, String column, Unifiable<?> value) {
		if (extractFromSome(value).filter(Aggregating.class::isInstance).isPresent()) {
			throw new IllegalStateException("relation '" + relation + "': column '" + column
					+ "' holds an aggregation marker inside some — an aggregation over the values"
					+ " of an optional column is not built");
		}
		asAggregating(value)
				.filter(aggregating -> aggregating.claim(owner))
				.flatMap(aggregating -> asIgnored(aggregating.getResult()))
				.ifPresent(result -> result.claim(owner));
		asIgnored(value).ifPresent(ignored -> ignored.claim(owner));
	}

	/**
	 * The role of the column that holds the value, in the literal of this owner. A marker of
	 * another owner is the plain variable it delegates to, so its column is a group column.
	 */
	static Role of(Owner owner, Unifiable<?> value) {
		Optional<Aggregating<?, ?>> aggregating = asAggregating(value)
				.filter(marker -> marker.isOwnedBy(owner));
		if (aggregating.isPresent()) {
			boolean unread = asIgnored(aggregating.get().getResult())
					.filter(result -> result.isOwnedBy(owner))
					.isPresent();
			return unread ? new IgnoredColumn() : new AggregatedColumn(aggregating.get());
		}
		if (!asIgnored(value).filter(ignored -> ignored.isOwnedBy(owner)).isPresent()) {
			return new GroupColumn(value);
		}
		return value instanceof Ignored ? new IgnoredColumn() : new ValuedOnly();
	}

	private static Optional<Aggregating<?, ?>> asAggregating(Unifiable<?> value) {
		return Optional.of(value)
				.filter(Aggregating.class::isInstance)
				.<Aggregating<?, ?>> map(Aggregating.class::cast);
	}

	/** The projection marker at the arg, or one level inside a some(): present, don't care. */
	static Optional<Ignored<?>> asIgnored(Term<?> value) {
		if (value instanceof Ignored) {
			return Optional.of((Ignored<?>) value);
		}
		return extractFromSome(value)
				.filter(Ignored.class::isInstance)
				.map(inner -> (Ignored<?>) inner);
	}

	private static Optional<Object> extractFromSome(Term<?> value) {
		return value.asVal()
				.flatMap(MiniKanren::asLOption)
				.filter(option -> !option.isNone())
				.map(LOption::getValue);
	}

	/** The column's argument in the head of the generated relation, if the column has a place there. */
	abstract Optional<Unifiable<?>> headArgument();

	/** The column in the head of the generated relation, from the column of the full relation. */
	abstract Optional<Property<?>> headColumn(Property<?> column);

	/** How the column shows in the generated relation's name; empty when it leaves no trace there. */
	abstract Optional<String> named(Property<?> column);

	boolean isGroup() {
		return false;
	}

	/** The marker of an aggregated column. */
	Optional<Aggregating<?, ?>> aggregation() {
		return Optional.empty();
	}

	/** A column that holds a variable or a value: it stays in the head as it is. */
	@RequiredArgsConstructor
	private static final class GroupColumn extends Role {
		private final Unifiable<?> value;

		@Override
		Optional<Unifiable<?>> headArgument() {
			return Optional.of(value);
		}

		@Override
		Optional<Property<?>> headColumn(Property<?> column) {
			return Optional.of(column);
		}

		@Override
		Optional<String> named(Property<?> column) {
			return Optional.of(column.getName());
		}

		@Override
		boolean isGroup() {
			return true;
		}
	}

	/** A column that holds {@code ignored()}. */
	private static final class IgnoredColumn extends Role {
		@Override
		Optional<Unifiable<?>> headArgument() {
			return Optional.empty();
		}

		@Override
		Optional<Property<?>> headColumn(Property<?> column) {
			return Optional.empty();
		}

		@Override
		Optional<String> named(Property<?> column) {
			return Optional.empty();
		}
	}

	/**
	 * A column that holds {@code some(ignored())}. It has no place in the head and it does show in
	 * the name: a call that ignores a column whole and one that keeps only its valued rows are two
	 * relations with a table each.
	 */
	private static final class ValuedOnly extends Role {
		@Override
		Optional<Unifiable<?>> headArgument() {
			return Optional.empty();
		}

		@Override
		Optional<Property<?>> headColumn(Property<?> column) {
			return Optional.empty();
		}

		@Override
		Optional<String> named(Property<?> column) {
			return Optional.of("some(" + column.getName() + ")");
		}
	}

	/**
	 * A column that holds an aggregation marker: the result takes its place in the head. The
	 * result's column is named by the aggregation and the column it reads, as in
	 * queued[min(id),isbn], and is in the aggregation's namespace: a minimum and a maximum over one
	 * column, or two authors' aggregations of one name, are two relations with a table each.
	 */
	@RequiredArgsConstructor
	private static final class AggregatedColumn extends Role {
		private final Aggregating<?, ?> marker;

		@Override
		Optional<Unifiable<?>> headArgument() {
			return Optional.of(marker.getResult());
		}

		@Override
		Optional<Property<?>> headColumn(Property<?> column) {
			return Optional.of(Property.of(marker.getAggregation().namespace(), resultName(column)));
		}

		@Override
		Optional<String> named(Property<?> column) {
			return Optional.of(resultName(column));
		}

		private String resultName(Property<?> column) {
			return marker.getAggregation().name() + "(" + column.getName() + ")";
		}

		@Override
		Optional<Aggregating<?, ?>> aggregation() {
			return Optional.of(marker);
		}
	}
}
