package org.clauseway.pldb.relations.literals;

// ABOUTME: The aggregation marker: a column that holds one aggregates the rows of its relation,
// ABOUTME: grouped by the columns that hold a variable or a value.

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;
import static org.clauseway.pldb.relations.Aggregating.min;
import static org.clauseway.pldb.relations.Ignored.ignored;

import java.util.List;
import java.util.stream.Collectors;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.AnswerSource;
import org.clauseway.pldb.inmemory.AnswerStore;
import org.junit.Test;

public class AggregatingTest {

	private static External<?> reservation(AnswerSource db, Unifiable<Integer> id, Unifiable<String> isbn,
			Unifiable<Integer> member) {
		return Literal.relation(AggregatingTest.class, "reservation")
				.arg("id", id).indexed()
				.arg("isbn", isbn)
				.arg("member", member)
				.from(db);
	}

	/** A reservation seen through a rule, so the aggregation reads a tabled relation. */
	private static Literal<?> queued(AnswerSource db, Unifiable<Integer> id, Unifiable<String> isbn,
			Unifiable<Integer> member) {
		return Literal.relation(AggregatingTest.class, "queued")
				.arg("id", id)
				.arg("isbn", isbn)
				.arg("member", member)
				.solving(reservation(db, id, isbn, member));
	}

	// two books: "dune" is reserved three times, "emma" once
	private static AnswerStore db() {
		return AnswerStore.empty().asserting(
				reservation(null, lval(12), lval("dune"), lval(1)),
				reservation(null, lval(4), lval("dune"), lval(2)),
				reservation(null, lval(9), lval("dune"), lval(1)),
				reservation(null, lval(7), lval("emma"), lval(3)));
	}

	private static List<String> rows(Goal goal, Unifiable<?>... columns) {
		return Query.of(goal).solve(lval(Tuple.ofAll((Object[]) columns)))
				.map(Object::toString)
				.sorted()
				.collect(Collectors.toList());
	}

	@Test(timeout = 5000)
	public void aMarkerOverARuleGivesOneRowPerGroup() {
		Unifiable<String> isbn = lvar();
		Unifiable<Integer> first = lvar();

		assertThat(rows(queued(db(), min(first), isbn, ignored()), isbn, first))
				.containsExactly("{({dune}, {4})}", "{({emma}, {7})}");
	}

	@Test(timeout = 5000)
	public void aGroupColumnWithAValueAsksForOneGroup() {
		Unifiable<Integer> first = lvar();

		assertThat(rows(queued(db(), min(first), lval("dune"), ignored()), first))
				.containsExactly("{({4})}");
	}

	@Test(timeout = 5000)
	public void aMarkerOverASourceGivesOneRowPerGroup() {
		Unifiable<String> isbn = lvar();
		Unifiable<Integer> first = lvar();

		assertThat(rows(reservation(db(), min(first), isbn, ignored()), isbn, first))
				.containsExactly("{({dune}, {4})}", "{({emma}, {7})}");
	}

	@Test
	public void anAggregatedCallIsNotAFact() {
		Unifiable<Integer> first = lvar();

		assertThatThrownBy(() -> reservation(db(), min(first), lval("dune"), ignored()).fact())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("reservation[isbn,min(id)]")
				.hasMessageContaining("an aggregated row is a question, not a fact");
	}
}
