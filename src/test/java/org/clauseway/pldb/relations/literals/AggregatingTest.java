package org.clauseway.pldb.relations.literals;

// ABOUTME: The aggregation marker: a column that holds one aggregates the rows of its relation,
// ABOUTME: grouped by the columns that hold a variable or a value.

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.clauseway.logic.nogoods.Exclusion.exclude;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;
import static org.clauseway.pldb.relations.Aggregating.count;
import static org.clauseway.pldb.relations.Aggregating.max;
import static org.clauseway.pldb.relations.Aggregating.min;
import static org.clauseway.pldb.relations.Aggregating.sumInt;
import static org.clauseway.pldb.relations.Ignored.ignored;

import java.util.List;
import java.util.stream.Collectors;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.unification.structures.LOption;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.AnswerProducer;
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

	@Test(timeout = 5000)
	public void twoAggregationsOfOneColumnAnswerFromSeparateTables() {
		Unifiable<String> isbn = lvar();
		Unifiable<Integer> first = lvar();
		Unifiable<Integer> last = lvar();

		assertThat(rows(queued(db(), min(first), isbn, ignored()).and(queued(db(), max(last), isbn, ignored())),
				isbn, first, last))
				.containsExactly("{({dune}, {4}, {12})}", "{({emma}, {7}, {7})}");
	}

	/** A reservation that holds only while a variable of the rule's body is no id of a "dune" reservation. */
	private static Literal<?> waived(AnswerSource db, Unifiable<Integer> id, Unifiable<String> isbn,
			Unifiable<Integer> member) {
		Unifiable<Integer> waiver = lvar();
		return Literal.relation(AggregatingTest.class, "waived")
				.arg("id", id)
				.arg("isbn", isbn)
				.arg("member", member)
				.solving(reservation(db, id, isbn, member).and(exclude(reservation(db, waiver, lval("dune"), lvar()))));
	}

	/** A reservation whose id the rule's body leaves free. */
	private static Literal<?> unnumbered(AnswerSource db, Unifiable<Integer> id, Unifiable<String> isbn,
			Unifiable<Integer> member) {
		return Literal.relation(AggregatingTest.class, "unnumbered")
				.arg("id", id)
				.arg("isbn", isbn)
				.arg("member", member)
				.solving(reservation(db, lvar(), isbn, member));
	}

	/** A reservation whose id the rule's body only keeps away from a value. */
	private static Literal<?> anyButThree(AnswerSource db, Unifiable<Integer> id, Unifiable<String> isbn,
			Unifiable<Integer> member) {
		return Literal.relation(AggregatingTest.class, "anyButThree")
				.arg("id", id)
				.arg("isbn", isbn)
				.arg("member", member)
				.solving(reservation(db, lvar(), isbn, member).and(exclude(id.unifies(3))));
	}

	@Test(timeout = 5000)
	public void aRowThatHoldsUnderAConditionRefuses() {
		Unifiable<String> isbn = lvar();
		Unifiable<Integer> first = lvar();

		assertThatThrownBy(() -> rows(waived(db(), min(first), isbn, ignored()), isbn, first))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("waived")
				.hasMessageContaining("holds only under a condition");
	}

	@Test(timeout = 5000)
	public void aRowWithAFreeColumnRefuses() {
		Unifiable<String> isbn = lvar();
		Unifiable<Integer> first = lvar();

		assertThatThrownBy(() -> rows(unnumbered(db(), min(first), isbn, ignored()), isbn, first))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("unnumbered")
				.hasMessageContaining("column 'id' has no value");
	}

	@Test(timeout = 5000)
	public void aRowWithAColumnThatIsOnlyConstrainedRefuses() {
		Unifiable<String> isbn = lvar();
		Unifiable<Integer> first = lvar();

		assertThatThrownBy(() -> rows(anyButThree(db(), min(first), isbn, ignored()), isbn, first))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("anyButThree")
				.hasMessageContaining("column 'id' has no value");
	}

	/** The reservations as a producer that gives every row twice. */
	private static External<?> repeated(AnswerSource db, Unifiable<Integer> id, Unifiable<String> isbn,
			Unifiable<Integer> member) {
		AnswerProducer once = AnswerProducer.of(db);
		AnswerProducer twice = (probe, emit) -> once.produce(probe, emit)
				.flatMap(given -> once.produce(probe, emit));
		return Literal.relation(AggregatingTest.class, "reservation")
				.arg("id", id).indexed()
				.arg("isbn", isbn)
				.arg("member", member)
				.produced(twice);
	}

	@Test(timeout = 5000)
	public void aCountCountsTheRowsOfTheGroup() {
		Unifiable<String> isbn = lvar();
		Unifiable<Long> reservations = lvar();

		assertThat(rows(queued(db(), count(reservations), isbn, ignored()), isbn, reservations))
				.containsExactly("{({dune}, {3})}", "{({emma}, {1})}");
	}

	@Test(timeout = 5000)
	public void rowsThatDifferOnlyInAnIgnoredColumnAreTwoValues() {
		// member 1 reserved "dune" twice: the ids keep the two rows apart, so 1 + 2 + 1
		Unifiable<String> isbn = lvar();
		Unifiable<Integer> members = lvar();

		assertThat(rows(queued(db(), ignored(), isbn, sumInt(members)), isbn, members))
				.containsExactly("{({dune}, {4})}", "{({emma}, {3})}");
	}

	@Test(timeout = 5000)
	public void aRowAProducerGivesTwiceIsOneRow() {
		Unifiable<String> isbn = lvar();
		Unifiable<Long> reservations = lvar();

		assertThat(rows(repeated(db(), count(reservations), isbn, ignored()), isbn, reservations))
				.containsExactly("{({dune}, {3})}", "{({emma}, {1})}");
	}

	@Test(timeout = 5000)
	public void anEmptyGroupGivesNoRow() {
		Unifiable<Integer> id = lvar();
		Unifiable<Long> reservations = lvar();
		Unifiable<Integer> members = lvar();

		assertThat(rows(queued(db(), min(id), lval("ulysses"), ignored()), id)).isEmpty();
		assertThat(rows(queued(db(), max(id), lval("ulysses"), ignored()), id)).isEmpty();
		assertThat(rows(queued(db(), count(reservations), lval("ulysses"), ignored()), reservations)).isEmpty();
		assertThat(rows(queued(db(), ignored(), lval("ulysses"), sumInt(members)), members)).isEmpty();
	}

	@Test(timeout = 5000)
	public void aCallWithNoGroupColumnIsOneGroupOverTheWholeRelation() {
		Unifiable<Long> reservations = lvar();

		assertThat(rows(queued(db(), count(reservations), ignored(), ignored()), reservations))
				.containsExactly("{({4})}");
		assertThat(rows(queued(AnswerStore.empty(), count(reservations), ignored(), ignored()), reservations))
				.isEmpty();
	}

	@Test(timeout = 5000)
	public void anOptionAroundACallGivesNoneForAnEmptyGroup() {
		AnswerStore db = db();
		Unifiable<LOption<Long>> reservations = lvar();

		assertThat(rows(Literal.<Long> option(n -> queued(db, count(n), lval("dune"), ignored()), reservations),
				reservations)).containsExactly("{({Some({3})})}");
		assertThat(rows(Literal.<Long> option(n -> queued(db, count(n), lval("ulysses"), ignored()), reservations),
				reservations)).containsExactly("{({None})}");
	}

	@Test(timeout = 5000)
	public void anOptionAroundACallWithNoGroupColumnGivesNoneOverAnEmptyRelation() {
		AnswerStore none = AnswerStore.empty();
		Unifiable<LOption<Long>> reservations = lvar();

		assertThat(rows(Literal.<Long> option(n -> queued(none, count(n), ignored(), ignored()), reservations),
				reservations)).containsExactly("{({None})}");
	}

	@Test(timeout = 5000)
	public void aFlagAroundACallTellsWhetherTheGroupExists() {
		AnswerStore db = db();
		Unifiable<Boolean> reserved = lvar();

		assertThat(rows(Literal.flag(queued(db, count(ignored()), lval("dune"), ignored()), reserved), reserved))
				.containsExactly("{({true})}");
		assertThat(rows(Literal.flag(queued(db, count(ignored()), lval("ulysses"), ignored()), reserved), reserved))
				.containsExactly("{({false})}");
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
