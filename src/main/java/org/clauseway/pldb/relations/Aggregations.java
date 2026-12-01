package org.clauseway.pldb.relations;

// ABOUTME: The aggregations a call can ask for by name, and the door for one of the caller's own
// ABOUTME: over any type a column holds.

import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Aggregations {

	/** The smallest value of the group, by the values' own order. */
	public static <T extends Comparable<? super T>> Aggregation<T, T> min() {
		return of("min", Collectors.collectingAndThen(
				Collectors.minBy(Comparator.<T> naturalOrder()), Optional::get));
	}

	/** The largest value of the group, by the values' own order. */
	public static <T extends Comparable<? super T>> Aggregation<T, T> max() {
		return of("max", Collectors.collectingAndThen(
				Collectors.maxBy(Comparator.<T> naturalOrder()), Optional::get));
	}

	/** The number of rows in the group. */
	public static <T> Aggregation<T, Long> count() {
		return of("count", Collectors.counting());
	}

	/** The sum of the group's values. */
	public static Aggregation<Integer, Integer> sumInt() {
		return of("sum", Collectors.summingInt(Integer::intValue));
	}

	/** An aggregation of the caller's own, told apart from every other by its name. */
	public static <T, R> Aggregation<T, R> of(String name, Collector<T, ?, R> collector) {
		return new Aggregation<T, R>() {
			@Override
			public String name() {
				return name;
			}

			@Override
			public Collector<T, ?, R> collector() {
				return collector;
			}
		};
	}
}
