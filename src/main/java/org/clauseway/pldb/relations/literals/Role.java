package org.clauseway.pldb.relations.literals;

// ABOUTME: What a call asks of one column of its relation, read from the value the caller put there:
// ABOUTME: group by it, ignore it, or aggregate it.

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.clauseway.logic.unification.MiniKanren;
import org.clauseway.logic.unification.structures.LOption;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.relations.Aggregating;
import org.clauseway.pldb.relations.Property;

/**
 * A column that holds a variable or a value is a group column. A column
 * that holds {@code ignored()} is ignored, and one that holds
 * {@code some(ignored())} is ignored where it holds a value: the rows
 * with none are left out. A column that holds an aggregation marker is
 * aggregated, unless the marker's result is {@code ignored()}: an
 * aggregation nobody reads asks only whether the group has a row, which
 * is what an ignored column asks.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
final class Role {

	private final boolean ignored;
	private final boolean present;
	private final Optional<Aggregating<?, ?>> aggregation;

	/**
	 * The role of the relation's column that holds the value. The markers in it are claimed: the
	 * first head a marker appears in owns it.
	 */
	static Role claimed(String relation, String column, Unifiable<?> value) {
		if (inSome(value).filter(Aggregating.class::isInstance).isPresent()) {
			throw new IllegalStateException("relation '" + relation + "': column '" + column
					+ "' holds an aggregation marker inside some — an aggregation over the values"
					+ " of an optional column is not built");
		}
		Optional<Aggregating<?, ?>> marker = Optional.of(value)
				.filter(Aggregating.class::isInstance)
				.<Aggregating<?, ?>> map(Aggregating.class::cast)
				.filter(Aggregating::claim);
		boolean unread = marker.map(Aggregating::getResult).map(Projection::claimed).orElse(false);
		boolean ignored = unread || Projection.claimed(value);
		return new Role(ignored, ignored && inSome(value).isPresent(), marker.filter(read -> !unread));
	}

	private static Optional<Object> inSome(Unifiable<?> value) {
		return value.asVal()
				.flatMap(MiniKanren::asLOption)
				.filter(option -> !option.isNone())
				.map(LOption::getValue);
	}

	boolean isIgnored() {
		return ignored;
	}

	/** Ignored where it holds a value: the call keeps the rows with a value in this column. */
	boolean isPresent() {
		return present;
	}

	boolean isGroup() {
		return !ignored && !aggregation.isPresent();
	}

	Optional<Aggregating<?, ?>> aggregation() {
		return aggregation;
	}

	/**
	 * The columns a call keeps only the valued rows of, as they stand in a generated relation's
	 * name after its head: a call that ignores a column whole and one that ignores it where it
	 * holds a value are two relations.
	 */
	static String present(List<Property<?>> columns, List<Role> roles) {
		return IntStream.range(0, columns.size())
				.filter(position -> roles.get(position).isPresent())
				.mapToObj(position -> ";some(" + columns.get(position).getName() + ")")
				.collect(Collectors.joining());
	}
}
