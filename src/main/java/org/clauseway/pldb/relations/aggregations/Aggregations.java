package org.clauseway.pldb.relations.aggregations;

// ABOUTME: The aggregations a call can ask for by name, and the door for one of the caller's own
// ABOUTME: over any type a column holds.

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BinaryOperator;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.clauseway.logic.finitedomain.capabilities.Arithmetic;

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

	/**
	 * The sum of the group's values, in the type of the values: one sum
	 * for every number a column holds, as a database has one. The addition
	 * is exact, so a sum that leaves its type refuses.
	 */
	public static <T extends Number> Aggregation<T, T> sum() {
		return shipped("sum", Collectors.collectingAndThen(Collectors.reducing(Aggregations::<T> added), Optional::get));
	}

	@SuppressWarnings("unchecked")
	private static <T extends Number> T added(T sum, T value) {
		return (T) Optional.ofNullable(ADDITIONS.get(value.getClass()))
				.orElseThrow(() -> new IllegalStateException("sum over " + value.getClass().getName()
						+ ": a sum adds Integer, Long, Double, BigInteger or BigDecimal"))
				.apply(sum, value);
	}

	/** The additions a sum knows, by the type of the values it adds. */
	private static final Map<Class<?>, BinaryOperator<Object>> ADDITIONS = new HashMap<>();

	static {
		addition(Integer.class, Arithmetic.INTS::plus);
		addition(Long.class, Arithmetic.LONGS::plus);
		addition(BigInteger.class, Arithmetic.BIG_INTEGERS::plus);
		addition(BigDecimal.class, Arithmetic.BIG_DECIMALS::plus);
		addition(Double.class, Double::sum);
	}

	private static <N> void addition(Class<N> type, BinaryOperator<N> plus) {
		ADDITIONS.put(type, (sum, value) -> plus.apply(type.cast(sum), type.cast(value)));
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
