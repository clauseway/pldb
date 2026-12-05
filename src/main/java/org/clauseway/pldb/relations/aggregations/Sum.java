package org.clauseway.pldb.relations.aggregations;

// ABOUTME: The sum of a group's values in one type, by that type's exact addition; a value of
// ABOUTME: another type refuses by the sum's name.

import java.util.Optional;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class Sum {

	/**
	 * A sum has a name for each type it adds, so the sums of two types over
	 * one column are two relations with a table each. A value of another
	 * type than the sum's refuses: the caller gave the column a type its
	 * rows do not have.
	 */
	static <T> Aggregation<T, T> of(String name, Class<T> type, BinaryOperator<T> plus) {
		return Aggregation.of(Aggregation.class, name, Collectors.collectingAndThen(
				Collectors.mapping(value -> typed(name, type, value), Collectors.reducing(plus)),
				Optional::get));
	}

	private static <T> T typed(String name, Class<T> type, Object value) {
		if (!type.isInstance(value)) {
			throw new IllegalStateException(name + " over " + value.getClass().getName() + ": " + name
					+ " adds " + type.getName());
		}
		return type.cast(value);
	}
}
