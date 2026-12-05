package org.clauseway.pldb.relations.markers;

// ABOUTME: The aggregation marker: a column that holds one is aggregated over the rows of its
// ABOUTME: relation, grouped by the columns that hold a variable or a value.

import java.math.BigDecimal;
import java.math.BigInteger;
import lombok.Getter;
import org.clauseway.logic.unification.structures.LList;
import org.clauseway.pldb.relations.aggregations.Aggregation;
import org.clauseway.pldb.relations.aggregations.Aggregations;
import org.clauseway.logic.unification.terms.Unifiable;

/**
 * A column the caller aggregates, stated at the call site. The marker
 * has the type of the column and holds the variable the result is
 * unified with. Only the builder reads the wrapper: the call becomes a
 * call of a generated rule whose head is the group columns and the
 * results. Outside any literal it refuses at the first walk.
 */
@Getter
public final class Aggregating<T, R> extends MagicVar<T> {

	private final Aggregation<T, R> aggregation;
	private final Unifiable<R> result;

	private Aggregating(Aggregation<T, R> aggregation, Unifiable<R> result) {
		this.aggregation = aggregation;
		this.result = result;
	}

	@Override
	protected String unclaimed() {
		return "an aggregation marker no literal claimed — an aggregation is a literal's column, not a variable";
	}

	/** The one marker: the column's values aggregated, the result in the variable. */
	public static <T, R> Unifiable<T> aggregating(Aggregation<T, R> aggregation, Unifiable<R> result) {
		return new Aggregating<>(aggregation, result);
	}

	public static <T extends Comparable<? super T>> Unifiable<T> min(Unifiable<T> result) {
		return aggregating(Aggregations.min(), result);
	}

	public static <T extends Comparable<? super T>> Unifiable<T> max(Unifiable<T> result) {
		return aggregating(Aggregations.max(), result);
	}

	public static <T extends Comparable<? super T>> Unifiable<T> bagof(Unifiable<LList<T>> result) {
		return aggregating(Aggregations.bagof(), result);
	}

	public static <T> Unifiable<T> countInt(Unifiable<Integer> result) {
		return aggregating(Aggregations.countInt(), result);
	}

	public static <T> Unifiable<T> countLong(Unifiable<Long> result) {
		return aggregating(Aggregations.countLong(), result);
	}

	public static Unifiable<Integer> sumInt(Unifiable<Integer> result) {
		return aggregating(Aggregations.sumInt(), result);
	}

	public static Unifiable<Long> sumLong(Unifiable<Long> result) {
		return aggregating(Aggregations.sumLong(), result);
	}

	public static Unifiable<Double> sumDouble(Unifiable<Double> result) {
		return aggregating(Aggregations.sumDouble(), result);
	}

	public static Unifiable<BigInteger> sumBigInteger(Unifiable<BigInteger> result) {
		return aggregating(Aggregations.sumBigInteger(), result);
	}

	public static Unifiable<BigDecimal> sumBigDecimal(Unifiable<BigDecimal> result) {
		return aggregating(Aggregations.sumBigDecimal(), result);
	}

	public static <T extends Number> Unifiable<T> mean(Unifiable<Double> result) {
		return aggregating(Aggregations.mean(), result);
	}
}
