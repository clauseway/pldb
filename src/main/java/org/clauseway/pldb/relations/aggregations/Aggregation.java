package org.clauseway.pldb.relations.aggregations;

// ABOUTME: An aggregation: many values of one column made into one value, known by its namespace
// ABOUTME: and name, and computed in memory by a collector. It holds the ones a call can ask for by name.

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import org.clauseway.logic.finitedomain.capabilities.Arithmetic;
import org.clauseway.logic.unification.structures.LList;

/**
 * What an aggregation marker asks for in the column where it stands.
 * The namespace and the name are the aggregation's identity: two
 * collectors cannot be compared, so the name stands for the function,
 * and the namespace keeps two authors' names apart. Both enter the
 * result column of the relation the aggregated call generates, so two
 * aggregations over one column answer from separate tables.
 */
public interface Aggregation<T, R> {

	String namespace();

	String name();

	/** The computation over the values of one group; a group is never empty. */
	Collector<T, ?, R> collector();

	/** The smallest value of the group, by the values' own order. */
	static <T extends Comparable<? super T>> Aggregation<T, T> min() {
		return of(Aggregation.class, "min", Collectors.collectingAndThen(
				Collectors.minBy(Comparator.<T> naturalOrder()), Optional::get));
	}

	/** The largest value of the group, by the values' own order. */
	static <T extends Comparable<? super T>> Aggregation<T, T> max() {
		return of(Aggregation.class, "max", Collectors.collectingAndThen(
				Collectors.maxBy(Comparator.<T> naturalOrder()), Optional::get));
	}

	/**
	 * The values of the group as a list, in the values' own order, so the
	 * list is the same in whatever order the rows came. A value that two
	 * rows hold is in the list twice. An empty group gives no row, as for
	 * every aggregation, so the list is never empty.
	 */
	static <T extends Comparable<? super T>> Aggregation<T, LList<T>> bagof() {
		return of(Aggregation.class, "bagof", Collectors.collectingAndThen(Collectors.<T> toList(),
				values -> LList.ofAll(values.stream().sorted().collect(Collectors.toList())).get()));
	}

	/**
	 * The number of rows in the group, as an int. A count has a name for
	 * each type it gives, as a sum has: the caller compares it with a
	 * number of that type. A count that leaves its type refuses.
	 */
	static <T> Aggregation<T, Integer> countInt() {
		return of(Aggregation.class, "countInt", Collectors.collectingAndThen(Collectors.counting(), Math::toIntExact));
	}

	/** The number of rows in the group, as a long. */
	static <T> Aggregation<T, Long> countLong() {
		return of(Aggregation.class, "countLong", Collectors.counting());
	}

	/** The sum of a group of ints. The addition is exact, so a sum that leaves its type refuses. */
	static Aggregation<Integer, Integer> sumInt() {
		return Sum.of("sumInt", Integer.class, Arithmetic.INTS::plus);
	}

	/** The sum of a group of longs. The addition is exact, so a sum that leaves its type refuses. */
	static Aggregation<Long, Long> sumLong() {
		return Sum.of("sumLong", Long.class, Arithmetic.LONGS::plus);
	}

	/** The sum of a group of doubles. */
	static Aggregation<Double, Double> sumDouble() {
		return Sum.of("sumDouble", Double.class, Double::sum);
	}

	static Aggregation<BigInteger, BigInteger> sumBigInteger() {
		return Sum.of("sumBigInteger", BigInteger.class, Arithmetic.BIG_INTEGERS::plus);
	}

	/** The sum of a group of decimals, in the engine's one form for a value: without the zeros at its end. */
	static Aggregation<BigDecimal, BigDecimal> sumBigDecimal() {
		return Sum.of("sumBigDecimal", BigDecimal.class, Arithmetic.BIG_DECIMALS::plus);
	}

	/** The arithmetic mean of the group's values. */
	static <T extends Number> Aggregation<T, Double> mean() {
		return of(Aggregation.class, "mean", Collectors.averagingDouble(Number::doubleValue));
	}

	/**
	 * An aggregation of the caller's own. The class is its namespace, as a
	 * relation's is: two authors' aggregations of one name stay two.
	 */
	static <T, R> Aggregation<T, R> of(Class<?> namespace, String name, Collector<T, ?, R> collector) {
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
}
