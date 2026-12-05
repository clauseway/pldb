package org.clauseway.pldb.relations.literals;

// ABOUTME: The aggregation marker: a column that holds one aggregates the rows of its relation,
// ABOUTME: grouped by the columns that hold a variable or a value.

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.clauseway.logic.goals.Goal.defer;
import static org.clauseway.logic.nogoods.Exclusion.exclude;
import static org.clauseway.logic.unification.structures.LOption.none;
import static org.clauseway.logic.unification.structures.LOption.some;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;
import static org.clauseway.pldb.relations.markers.Aggregating.aggregating;
import static org.clauseway.pldb.relations.markers.Aggregating.bagof;
import static org.clauseway.pldb.relations.markers.Aggregating.countInt;
import static org.clauseway.pldb.relations.markers.Aggregating.countLong;
import static org.clauseway.pldb.relations.markers.Aggregating.max;
import static org.clauseway.pldb.relations.markers.Aggregating.mean;
import static org.clauseway.pldb.relations.markers.Aggregating.min;
import static org.clauseway.pldb.relations.markers.Aggregating.sumBigDecimal;
import static org.clauseway.pldb.relations.markers.Aggregating.sumBigInteger;
import static org.clauseway.pldb.relations.markers.Aggregating.sumDouble;
import static org.clauseway.pldb.relations.markers.Aggregating.sumInt;
import static org.clauseway.pldb.relations.markers.Aggregating.sumLong;
import static org.clauseway.pldb.relations.markers.Ignored.ignored;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.solving.Answer;
import org.clauseway.logic.solving.Call;
import org.clauseway.logic.solving.Measure;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.unification.structures.LList;
import org.clauseway.logic.unification.structures.LOption;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.AnswerProducer;
import org.clauseway.pldb.AnswerSource;
import org.clauseway.pldb.inmemory.AnswerStore;
import org.clauseway.pldb.relations.aggregations.Aggregation;
import org.clauseway.pldb.relations.aggregations.Aggregations;
import org.clauseway.pldb.relations.Relation;
import org.clauseway.pldb.relations.markers.Aggregating;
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

		assertThat(rows(queued(db(), countLong(reservations), isbn, ignored()), isbn, reservations))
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

	/** The lists a bagof gives for the title, one per answer, as Java lists. */
	private static <T extends Comparable<? super T>> List<List<T>> bags(
			Function<Unifiable<LList<T>>, Goal> call) {
		Unifiable<LList<T>> bag = lvar();
		return Query.of(call.apply(bag)).solve(bag)
				.map(reified -> reified.get().toValueStream().collect(Collectors.toList()))
				.collect(Collectors.toList());
	}

	@Test(timeout = 5000)
	public void aBagofListsTheValuesOfTheGroupInTheirOwnOrder() {
		// "dune" is reserved under the ids 12, 4 and 9, stored in that order
		assertThat(AggregatingTest.<Integer> bags(ids -> queued(db(), bagof(ids), lval("dune"), ignored())))
				.containsExactly(Arrays.asList(4, 9, 12));
		assertThat(AggregatingTest.<Integer> bags(ids -> reservation(db(), bagof(ids), lval("dune"), ignored())))
				.containsExactly(Arrays.asList(4, 9, 12));
	}

	@Test(timeout = 5000)
	public void aBagofHoldsAValueOnceForEachRowThatHasIt() {
		// member 1 reserved "dune" twice: the ids keep the two rows apart
		assertThat(AggregatingTest.<Integer> bags(members -> queued(db(), ignored(), lval("dune"), bagof(members))))
				.containsExactly(Arrays.asList(1, 1, 2));
	}

	@Test(timeout = 5000)
	public void aBagofGivesNoListForAnEmptyGroup() {
		assertThat(AggregatingTest.<Integer> bags(ids -> queued(db(), bagof(ids), lval("ulysses"), ignored())))
				.isEmpty();
	}

	@Test(timeout = 5000)
	public void aBagofGivesOneListPerGroup() {
		Unifiable<String> isbn = lvar();
		Unifiable<LList<Integer>> ids = lvar();

		assertThat(rows(queued(db(), bagof(ids), isbn, ignored()), isbn, ids))
				.containsExactly("{({dune}, {({4}, {9}, {12})})}", "{({emma}, {({7})})}");
	}

	@Test(timeout = 5000)
	public void aRowAProducerGivesTwiceIsOneRow() {
		Unifiable<String> isbn = lvar();
		Unifiable<Long> reservations = lvar();

		assertThat(rows(repeated(db(), countLong(reservations), isbn, ignored()), isbn, reservations))
				.containsExactly("{({dune}, {3})}", "{({emma}, {1})}");
	}

	@Test(timeout = 5000)
	public void anEmptyGroupGivesNoRow() {
		Unifiable<Integer> id = lvar();
		Unifiable<Long> reservations = lvar();
		Unifiable<Integer> members = lvar();

		assertThat(rows(queued(db(), min(id), lval("ulysses"), ignored()), id)).isEmpty();
		assertThat(rows(queued(db(), max(id), lval("ulysses"), ignored()), id)).isEmpty();
		assertThat(rows(queued(db(), countLong(reservations), lval("ulysses"), ignored()), reservations)).isEmpty();
		assertThat(rows(queued(db(), ignored(), lval("ulysses"), sumInt(members)), members)).isEmpty();
	}

	@Test(timeout = 5000)
	public void aCallWithNoGroupColumnIsOneGroupOverTheWholeRelation() {
		Unifiable<Long> reservations = lvar();

		assertThat(rows(queued(db(), countLong(reservations), ignored(), ignored()), reservations))
				.containsExactly("{({4})}");
		assertThat(rows(queued(AnswerStore.empty(), countLong(reservations), ignored(), ignored()), reservations))
				.isEmpty();
	}

	@Test(timeout = 5000)
	public void anOptionAroundACallGivesNoneForAnEmptyGroup() {
		AnswerStore db = db();
		Unifiable<LOption<Long>> reservations = lvar();

		assertThat(rows(Literal.<Long> option(n -> queued(db, countLong(n), lval("dune"), ignored()), reservations),
				reservations)).containsExactly("{({Some({3})})}");
		assertThat(rows(Literal.<Long> option(n -> queued(db, countLong(n), lval("ulysses"), ignored()), reservations),
				reservations)).containsExactly("{({None})}");
	}

	@Test(timeout = 5000)
	public void anOptionAroundACallWithNoGroupColumnGivesNoneOverAnEmptyRelation() {
		AnswerStore none = AnswerStore.empty();
		Unifiable<LOption<Long>> reservations = lvar();

		assertThat(rows(Literal.<Long> option(n -> queued(none, countLong(n), ignored(), ignored()), reservations),
				reservations)).containsExactly("{({None})}");
	}

	@Test(timeout = 5000)
	public void aFlagAroundACallTellsWhetherTheGroupExists() {
		AnswerStore db = db();
		Unifiable<Boolean> reserved = lvar();

		assertThat(rows(Literal.flag(queued(db, countLong(ignored()), lval("dune"), ignored()), reserved), reserved))
				.containsExactly("{({true})}");
		assertThat(rows(Literal.flag(queued(db, countLong(ignored()), lval("ulysses"), ignored()), reserved), reserved))
				.containsExactly("{({false})}");
	}

	/** A source that keeps the arguments of every probe it answers. */
	private static final class Recording implements AnswerSource {
		private final AnswerSource asked;
		private final List<String> probes = new ArrayList<>();

		private Recording(AnswerSource asked) {
			this.asked = asked;
		}

		@Override
		public Iterable<Answer<Relation>> answers(Call<Relation> probe) {
			probes.add(probe.getArguments().toString());
			return asked.answers(probe);
		}

		@Override
		public long estimate(Call<Relation> probe) {
			return asked.estimate(probe);
		}
	}

	@Test(timeout = 5000)
	public void aGroupColumnWithAValueAsksTheSourceForThatGroupOnly() {
		Recording source = new Recording(db());
		Unifiable<Integer> first = lvar();

		assertThat(rows(reservation(source, min(first), lval("dune"), ignored()), first))
				.containsExactly("{({4})}");
		assertThat(source.probes).containsExactly("{(_.0, {dune}, _.1)}");
	}

	@Test(timeout = 5000)
	public void aGroupColumnBoundBeforeTheCallAsksTheSourceForThatGroupOnly() {
		Recording source = new Recording(db());
		Unifiable<String> isbn = lvar();
		Unifiable<Integer> first = lvar();

		assertThat(rows(isbn.unifies("dune").and(reservation(source, min(first), isbn, ignored())), first))
				.containsExactly("{({4})}");
		assertThat(source.probes).containsExactly("{(_.0, {dune}, _.1)}");
	}

	@Test(timeout = 5000)
	public void aCallForOneGroupIsAnsweredFromTheTableOfAllGroups() {
		Recording source = new Recording(db());
		AtomicInteger aggregated = new AtomicInteger();
		Aggregation<Integer, Long> counted = Aggregations.of(AggregatingTest.class, "counted", Collectors.collectingAndThen(
				Collectors.<Integer> counting(), reservations -> {
					aggregated.incrementAndGet();
					return reservations;
				}));
		Unifiable<String> isbn = lvar();
		Unifiable<Long> each = lvar();
		Unifiable<Long> dune = lvar();

		assertThat(rows(queued(source, aggregating(counted, each), isbn, ignored())
				.and(queued(source, aggregating(counted, dune), lval("dune"), ignored())), isbn, each, dune))
				.containsExactly("{({dune}, {3}, {3})}", "{({emma}, {1}, {3})}");
		// two groups were aggregated and the source was read once: the second call ran no aggregation
		assertThat(aggregated.get()).isEqualTo(2);
		assertThat(source.probes).containsExactly("{(_.0, _.1, _.2)}");
	}

	/** tally(x, n) :- x = 1, n is the count of tally's own rows: an aggregation through its own recursion. */
	private static Literal<?> tally(Unifiable<Integer> x, Unifiable<Long> n) {
		return Literal.relation(AggregatingTest.class, "tally")
				.arg("x", x)
				.arg("n", n)
				.solving(x.unifies(1).and(defer(() -> tally(countLong(n), ignored()))));
	}

	@Test(timeout = 8000)
	public void anAggregationInsideItsOwnRecursionMeetsTheStrandRefusal() {
		Unifiable<Integer> x = lvar();
		Unifiable<Long> n = lvar();

		assertThatThrownBy(() -> rows(tally(x, n), x, n))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("blocked at unsealed")
				.hasMessageContaining("tally[countLong(x)]")
				.hasMessageContaining("aggregation over tally");
	}

	@Test(timeout = 5000)
	public void twoAggregationsWithOneNameFromTwoNamespacesKeepTheirOwnResults() {
		Aggregation<Integer, Integer> plain = Aggregations.of(AggregatingTest.class, "total",
				Collectors.summingInt(member -> member));
		Aggregation<Integer, Integer> tenfold = Aggregations.of(Recording.class, "total",
				Collectors.summingInt(member -> 10 * member));
		AnswerStore db = db();
		Unifiable<String> isbn = lvar();
		Unifiable<Integer> ones = lvar();
		Unifiable<Integer> tens = lvar();

		assertThat(rows(queued(db, ignored(), isbn, aggregating(plain, ones))
				.and(queued(db, ignored(), isbn, aggregating(tenfold, tens))), isbn, ones, tens))
				.containsExactly("{({dune}, {4}, {40})}", "{({emma}, {3}, {30})}");
	}

	@Test(timeout = 5000)
	public void severalMarkersInOneCallAggregateOverTheSameGroups() {
		Unifiable<String> isbn = lvar();
		Unifiable<Integer> first = lvar();
		Unifiable<Integer> members = lvar();

		// the smallest id and the sum of the members are not taken from one row
		assertThat(rows(queued(db(), min(first), isbn, sumInt(members)), isbn, first, members))
				.containsExactly("{({dune}, {4}, {4})}", "{({emma}, {7}, {3})}");
	}

	@Test(timeout = 5000)
	public void twoAggregationsOfTheCallersOwnWithTwoNamesKeepTheirOwnResults() {
		Aggregation<Integer, Integer> plain = Aggregations.of(AggregatingTest.class, "total",
				Collectors.summingInt(member -> member));
		Aggregation<Integer, Integer> tenfold = Aggregations.of(AggregatingTest.class, "tenfold",
				Collectors.summingInt(member -> 10 * member));
		AnswerStore db = db();
		Unifiable<String> isbn = lvar();
		Unifiable<Integer> ones = lvar();
		Unifiable<Integer> tens = lvar();

		assertThat(rows(queued(db, ignored(), isbn, aggregating(plain, ones))
				.and(queued(db, ignored(), isbn, aggregating(tenfold, tens))), isbn, ones, tens))
				.containsExactly("{({dune}, {4}, {40})}", "{({emma}, {3}, {30})}");
	}

	private static External<?> fee(AnswerSource db, Unifiable<Integer> loan, Unifiable<Long> cents,
			Unifiable<Double> rate) {
		return Literal.relation(AggregatingTest.class, "fee")
				.arg("loan", loan)
				.arg("cents", cents)
				.arg("rate", rate)
				.from(db);
	}

	@Test(timeout = 5000)
	public void theSumsAndTheMeanOverTheWholeRelation() {
		AnswerStore fees = AnswerStore.empty().asserting(
				fee(null, lval(1), lval(250L), lval(0.5)),
				fee(null, lval(2), lval(100L), lval(1.5)),
				fee(null, lval(3), lval(250L), lval(2.5)));
		Unifiable<Long> cents = lvar();
		Unifiable<Double> rates = lvar();
		Unifiable<Double> average = lvar();

		assertThat(rows(fee(fees, ignored(), sumLong(cents), ignored()), cents)).containsExactly("{({600})}");
		assertThat(rows(fee(fees, ignored(), ignored(), sumDouble(rates)), rates)).containsExactly("{({4.5})}");
		assertThat(rows(fee(fees, ignored(), ignored(), mean(average)), average)).containsExactly("{({1.5})}");
		assertThat(rows(fee(AnswerStore.empty(), ignored(), ignored(), mean(average)), average)).isEmpty();
	}

	private static External<?> copy(AnswerSource db, Unifiable<String> isbn, Unifiable<Integer> number,
			Unifiable<LOption<String>> room) {
		return Literal.relation(AggregatingTest.class, "copy")
				.arg("isbn", isbn)
				.arg("number", number)
				.arg("room", room)
				.from(db);
	}

	// "dune" has one copy in a room and one in none; "emma" has two in two rooms and one in none
	private static AnswerStore copies() {
		return AnswerStore.empty().asserting(
				copy(null, lval("dune"), lval(1), some(lval("north"))),
				copy(null, lval("dune"), lval(2), none()),
				copy(null, lval("emma"), lval(3), some(lval("north"))),
				copy(null, lval("emma"), lval(4), some(lval("south"))),
				copy(null, lval("emma"), lval(5), none()));
	}

	@Test(timeout = 5000)
	public void noneInAColumnIsAGroupColumnWithAValue() {
		Unifiable<String> isbn = lvar();
		Unifiable<Long> copies = lvar();

		assertThat(rows(copy(copies(), isbn, countLong(copies), none()), isbn, copies))
				.containsExactly("{({dune}, {1})}", "{({emma}, {1})}");
	}

	@Test(timeout = 5000)
	public void someOfIgnoredKeepsTheRowsWithAValueAndIsNoGroupColumn() {
		Unifiable<String> isbn = lvar();
		Unifiable<Long> copies = lvar();

		// "emma" is one group of two copies, not a group per room
		assertThat(rows(copy(copies(), isbn, countLong(copies), some(ignored())), isbn, copies))
				.containsExactly("{({dune}, {1})}", "{({emma}, {2})}");
	}

	@Test(timeout = 5000)
	public void someOfIgnoredAndIgnoredInOneColumnAreTwoCalls() {
		AnswerStore db = copies();
		Unifiable<String> isbn = lvar();
		Unifiable<Long> shelved = lvar();
		Unifiable<Long> all = lvar();

		assertThat(rows(copy(db, isbn, countLong(shelved), some(ignored()))
				.and(copy(db, isbn, countLong(all), ignored())), isbn, shelved, all))
				.containsExactly("{({dune}, {1}, {2})}", "{({emma}, {2}, {3})}");
	}

	@Test
	public void anAggregationMarkerInsideSomeRefuses() {
		Unifiable<String> isbn = lvar();
		Unifiable<String> last = lvar();

		assertThatThrownBy(() -> copy(copies(), isbn, ignored(), some(max(last))))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("copy")
				.hasMessageContaining("column 'room'")
				.hasMessageContaining("an aggregation marker inside some");
	}

	private static final Measure<Long> COST = Measure.of(AggregatingTest.class, "cost", Semirings.MIN_PLUS);

	/** Two ways to port 1, the cheaper at 5; one way to port 2, at 9. */
	private static Literal<?> fare(Unifiable<Integer> port) {
		return Literal.relation(AggregatingTest.class, "fare")
				.arg("port", port)
				.solving(port.unifies(1).and(COST.factor(7L))
						.or(port.unifies(1).and(COST.factor(5L)))
						.or(port.unifies(2).and(COST.factor(9L))));
	}

	private static List<String> costs(Goal goal, Unifiable<Long> ports) {
		return Query.of(goal).weighted(COST).select(ports).rows()
				.map(row -> row.get(ports) + " at " + row.value(COST))
				.sorted()
				.collect(Collectors.toList());
	}

	@Test(timeout = 5000)
	public void aGroupsRowHoldsNoValueInAWeightedQuery() {
		Unifiable<Long> ports = lvar();

		// the two ports cost 5 and 9; their count is a fact about both and costs nothing
		assertThat(costs(fare(countLong(ports)), ports)).containsExactly("2 at 0");
		assertThat(costs(COST.factor(3L).and(fare(countLong(ports))), ports)).containsExactly("2 at 3");
	}

	/** One relation whose amount column the caller types. */
	private static <N> External<?> amount(AnswerSource db, Unifiable<Integer> id, Unifiable<N> value) {
		return Literal.relation(AggregatingTest.class, "amount")
				.arg("id", id)
				.arg("value", value)
				.from(db);
	}

	private static <N> List<Object> sums(Function<Unifiable<N>, Unifiable<N>> sum, Unifiable<N> first,
			Unifiable<N> second) {
		AnswerStore db = AnswerStore.empty().asserting(
				amount(null, lval(1), first),
				amount(null, lval(2), second));
		Unifiable<N> total = lvar();
		return Query.of(amount(db, ignored(), sum.apply(total))).solve(total)
				.<Object> map(solution -> solution.get())
				.collect(Collectors.toList());
	}

	@Test(timeout = 5000)
	public void aSumHasTheTypeOfTheValuesItAdds() {
		assertThat(sums(Aggregating::sumInt, lval(250), lval(350))).containsExactly(600);
		assertThat(sums(Aggregating::sumLong, lval(250L), lval(350L))).containsExactly(600L);
		assertThat(sums(Aggregating::sumDouble, lval(0.5), lval(1.25))).containsExactly(1.75);
		// a decimal comes in the engine's one form for a value, without the zeros at its end
		assertThat(sums(Aggregating::sumBigDecimal, lval(new BigDecimal("0.10")), lval(new BigDecimal("0.20"))))
				.containsExactly(new BigDecimal("0.3"));
		assertThat(sums(Aggregating::sumBigInteger, lval(BigInteger.TEN), lval(BigInteger.ONE)))
				.containsExactly(BigInteger.valueOf(11));
	}

	@Test(timeout = 5000)
	public void aSumThatLeavesItsTypeRefuses() {
		assertThatThrownBy(() -> sums(Aggregating::sumInt, lval(Integer.MAX_VALUE), lval(1)))
				.isInstanceOf(ArithmeticException.class);
	}

	/** A column the caller types as longs while its rows hold ints. */
	@SuppressWarnings("unchecked")
	private static Unifiable<Long> mistyped(int value) {
		return (Unifiable<Long>) (Unifiable<?>) lval(value);
	}

	@Test(timeout = 5000)
	public void aSumOverValuesOfAnotherTypeRefusesByTheType() {
		assertThatThrownBy(() -> sums(Aggregating::sumLong, mistyped(1), mistyped(2)))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("sumLong")
				.hasMessageContaining("java.lang.Integer");
		// one row is enough: the type is read from each value, not from an addition
		AnswerStore one = AnswerStore.empty().asserting(amount(null, lval(1), mistyped(1)));
		Unifiable<Long> total = lvar();
		assertThatThrownBy(() -> Query.of(amount(one, ignored(), sumLong(total))).solve(total).count())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("java.lang.Integer");
	}

	@Test(timeout = 5000)
	public void aCountHasTheTypeItsCallerAsksFor() {
		Unifiable<Integer> ints = lvar();
		Unifiable<Long> longs = lvar();

		assertThat(Query.of(queued(db(), countInt(ints), lval("dune"), ignored())).solve(ints)
				.<Object> map(solution -> solution.get())
				.collect(Collectors.toList())).containsExactly(3);
		assertThat(Query.of(queued(db(), countLong(longs), lval("dune"), ignored())).solve(longs)
				.<Object> map(solution -> solution.get())
				.collect(Collectors.toList())).containsExactly(3L);
		assertThat(queued(db(), countInt(ints), lval("dune"), ignored()).getRelation())
				.isNotEqualTo(queued(db(), countLong(longs), lval("dune"), ignored()).getRelation());
	}

	@Test
	public void sumsOfTwoTypesOverOneColumnAreTwoRelations() {
		// a table is kept per relation: with one relation for all, the sum asked second would be
		// read from the table of the first, whatever type its caller gave the column
		List<Relation> sums = Arrays.asList(
				amount(AnswerStore.empty(), ignored(), sumInt(lvar())).getRelation(),
				amount(AnswerStore.empty(), ignored(), sumLong(lvar())).getRelation(),
				amount(AnswerStore.empty(), ignored(), sumDouble(lvar())).getRelation(),
				amount(AnswerStore.empty(), ignored(), sumBigInteger(lvar())).getRelation(),
				amount(AnswerStore.empty(), ignored(), sumBigDecimal(lvar())).getRelation());

		assertThat(sums).doesNotHaveDuplicates();
	}

	@Test
	public void anIgnoredInputColumnOfAnAggregatedCallRefuses() {
		Unifiable<Long> reservations = lvar();

		assertThatThrownBy(() -> Literal.relation(AggregatingTest.class, "lookup")
				.arg("key", ignored()).ground()
				.arg("found", countLong(reservations))
				.from(db()))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("column 'key' is ground — an input cannot be projected away");
	}

	@Test
	public void twoLiteralsFromOneNamedRelationHaveTheirOwnColumns() {
		LiteralBuilder named = Literal.relation(AggregatingTest.class, "reservation");
		Unifiable<Integer> first = lvar();

		Literal<?> projected = named.arg("id", ignored()).arg("isbn", lval("dune")).arg("member", ignored())
				.from(db());
		Literal<?> aggregated = named.arg("id", min(first)).arg("isbn", lvar()).arg("member", ignored())
				.from(db());

		assertThat(projected.getRelation().getName()).isEqualTo("reservation[isbn]");
		assertThat(aggregated.getRelation().getName()).isEqualTo("reservation[min(id),isbn]");
	}

	@Test
	public void anAggregatedCallOverASourcePricesAsTheFullLiteral() {
		Unifiable<Integer> first = lvar();

		assertThat(reservation(db(), min(first), lval("dune"), ignored()).answers(Knowledge.empty()))
				.isEqualTo(reservation(db(), lvar(), lval("dune"), lvar()).answers(Knowledge.empty()))
				.isLessThan(Long.MAX_VALUE);
	}

	@Test
	public void anAggregatedCallIsNotAFact() {
		Unifiable<Integer> first = lvar();

		assertThatThrownBy(() -> reservation(db(), min(first), lval("dune"), ignored()).fact())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("reservation[min(id),isbn]")
				.hasMessageContaining("an aggregated row is a question, not a fact");
	}
}
