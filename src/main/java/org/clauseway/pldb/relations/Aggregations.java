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
		return shipped("min", Collectors.collectingAndThen(
				Collectors.minBy(Comparator.<T> naturalOrder()), Optional::get));
	}

	/** The largest value of the group, by the values' own order. */
	public static <T extends Comparable<? super T>> Aggregation<T, T> max() {
		return shipped("max", Collectors.collectingAndThen(
				Collectors.maxBy(Comparator.<T> naturalOrder()), Optional::get));
	}

	/** The number of rows in the group. */
	public static <T> Aggregation<T, Long> count() {
		return shipped("count", Collectors.counting());
	}

	/** The sum of the group's values. */
	public static Aggregation<Integer, Integer> sumInt() {
		return shipped("sumInt", Collectors.summingInt(Integer::intValue));
	}

	/** The sum of the group's values. */
	public static Aggregation<Long, Long> sumLong() {
		return shipped("sumLong", Collectors.summingLong(Long::longValue));
	}

	/** The sum of the group's values. */
	public static Aggregation<Double, Double> sumDouble() {
		return shipped("sumDouble", Collectors.summingDouble(Double::doubleValue));
	}

	/** The arithmetic mean of the group's values. */
	public static <T extends Number> Aggregation<T, Double> mean() {
		return shipped("mean", Collectors.averagingDouble(Number::doubleValue));
	}

	/**
	 * An aggregation of the caller's own. The class is its namespace, as a
	 * relation's is: two authors' aggregations of one name stay two.
	 */
	public static <T, R> Aggregation<T, R> of(Class<?> namespace, String name, Collector<T, ?, R> collector) {
		return new Aggregation<T, R>() {
			@Override
			public String namespace() {
				return namespace.getName();
			}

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

	private static <T, R> Aggregation<T, R> shipped(String name, Collector<T, ?, R> collector) {
		return of(Aggregations.class, name, collector);
	}
}
