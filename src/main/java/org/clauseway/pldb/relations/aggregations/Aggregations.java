package org.clauseway.pldb.relations.aggregations;

// ABOUTME: The aggregations a call can ask for by name, and the door for one of the caller's own
// ABOUTME: over any type a column holds.

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.BinaryOperator;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.clauseway.logic.finitedomain.capabilities.Arithmetic;
import org.clauseway.logic.unification.structures.LList;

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

	/**
	 * The values of the group as a list, in the values' own order, so the
	 * list is the same in whatever order the rows came. A value that two
	 * rows hold is in the list twice. An empty group gives no row, as for
	 * every aggregation, so the list is never empty.
	 */
	public static <T extends Comparable<? super T>> Aggregation<T, LList<T>> bagof() {
		return shipped("bagof", Collectors.collectingAndThen(Collectors.<T> toList(),
				values -> LList.ofAll(values.stream().sorted().collect(Collectors.toList())).get()));
	}

	/**
	 * The number of rows in the group, as an int. A count has a name for
	 * each type it gives, as a sum has: the caller compares it with a
	 * number of that type. A count that leaves its type refuses.
	 */
	public static <T> Aggregation<T, Integer> countInt() {
		return shipped("countInt", Collectors.collectingAndThen(Collectors.counting(), Math::toIntExact));
	}

	/** The number of rows in the group, as a long. */
	public static <T> Aggregation<T, Long> countLong() {
		return shipped("countLong", Collectors.counting());
	}

	/** The sum of a group of ints. The addition is exact, so a sum that leaves its type refuses. */
	public static Aggregation<Integer, Integer> sumInt() {
		return sum("sumInt", Integer.class, Arithmetic.INTS::plus);
	}

	/** The sum of a group of longs. The addition is exact, so a sum that leaves its type refuses. */
	public static Aggregation<Long, Long> sumLong() {
		return sum("sumLong", Long.class, Arithmetic.LONGS::plus);
	}

	/** The sum of a group of doubles. */
	public static Aggregation<Double, Double> sumDouble() {
		return sum("sumDouble", Double.class, Double::sum);
	}

	public static Aggregation<BigInteger, BigInteger> sumBigInteger() {
		return sum("sumBigInteger", BigInteger.class, Arithmetic.BIG_INTEGERS::plus);
	}

	/** The sum of a group of decimals, in the engine's one form for a value: without the zeros at its end. */
	public static Aggregation<BigDecimal, BigDecimal> sumBigDecimal() {
		return sum("sumBigDecimal", BigDecimal.class, Arithmetic.BIG_DECIMALS::plus);
	}

	/**
	 * A sum has a name for each type it adds, so the sums of two types over
	 * one column are two relations with a table each. A value of another
	 * type than the sum's refuses: the caller gave the column a type its
	 * rows do not have.
	 */
	private static <T> Aggregation<T, T> sum(String name, Class<T> type, BinaryOperator<T> plus) {
		return shipped(name, Collectors.collectingAndThen(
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
