package org.clauseway.pldb;

// ABOUTME: A rule literal inside a weighted query: the value its body states reaches
// ABOUTME: the row whether the literal is read or posted, and an exclusion adds none.

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.clauseway.logic.goals.Goal.defer;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.nogoods.Exclusion.exclude;
import static org.clauseway.logic.unification.terms.LVar.lvar;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.solving.Measure;
import org.clauseway.logic.solving.Answer;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.solving.Row;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.inmemory.AnswerStore;
import org.clauseway.pldb.relations.Relation;
import org.clauseway.pldb.relations.literals.External;
import org.clauseway.pldb.relations.literals.Literal;
import org.junit.Test;

public class WeightedRuleLiteralTest {

	private static final Measure<Long> COST = Measure.of(WeightedRuleLiteralTest.class, "cost", Semirings.MIN_PLUS);

	/** Two ways to port 1, the cheaper at 5; one way to port 2, at 9. */
	private static Literal<?> fare(Unifiable<Integer> port) {
		return Literal.relation(WeightedRuleLiteralTest.class, "fare")
				.arg("port", port)
				.solving(port.unifies(1).and(COST.factor(7L))
						.or(port.unifies(1).and(COST.factor(5L)))
						.or(port.unifies(2).and(COST.factor(9L))));
	}

	private static List<String> costs(Goal goal, Unifiable<Integer> port) {
		return Query.of(goal).weighted(COST).select(port).rows()
				.map(row -> row.get(port) + " at " + row.value(COST))
				.sorted()
				.collect(Collectors.toList());
	}

	@Test(timeout = 5000)
	public void aRuleLiteralThatIsReadGivesItsBestCost() {
		Unifiable<Integer> port = lvar();

		assertThat(costs(fare(port), port)).containsExactly("1 at 5", "2 at 9");
	}

	@Test(timeout = 5000)
	public void aRuleLiteralThatIsPostedGivesTheSameCost() {
		Unifiable<Integer> port = lvar();

		assertThat(costs(fare(port).posted(), port)).containsExactly("1 at 5", "2 at 9");
	}

	@Test(timeout = 5000)
	public void aBindingAfterThePostingKeepsTheCost() {
		Unifiable<Integer> port = lvar();

		assertThat(costs(fare(port).posted().and(port.unifies(1)), port)).containsExactly("1 at 5");
	}

	@Test(timeout = 5000)
	public void anExcludedRuleLiteralAddsNoCost() {
		Unifiable<Integer> port = lvar();

		assertThat(costs(port.unifies(3).and(COST.factor(2L)).and(exclude(fare(port))), port))
				.containsExactly("3 at 2");
	}

	/** Port 1 at 5 whoever carries; port 2 at 9 with one named carrier. */
	private static Literal<?> carried(Unifiable<Integer> port, Unifiable<String> carrier) {
		return Literal.relation(WeightedRuleLiteralTest.class, "carried")
				.arg("port", port)
				.arg("carrier", carrier)
				.solving(port.unifies(1).and(COST.factor(5L))
						.or(port.unifies(2).and(carrier.unifies("maersk")).and(COST.factor(9L))));
	}

	@Test(timeout = 5000)
	public void aPostedRowWithAFreeCellKeepsItsCostBesideAnotherRow() {
		Unifiable<Integer> port = lvar();
		Unifiable<Integer> read = lvar();

		assertThat(costs(carried(port, lvar()).posted(), port))
				.isEqualTo(costs(carried(read, lvar()), read))
				.containsExactly("1 at 5", "2 at 9");
	}

	@Test(timeout = 5000)
	public void aPostedRowWithAFreeCellKeepsItsCostWhenTheCellBindsLater() {
		Unifiable<Integer> port = lvar();
		Unifiable<String> carrier = lvar();

		assertThat(costs(carried(port, carrier).posted().and(carrier.unifies("msc")), port))
				.containsExactly("1 at 5");
	}

	private static External<?> leg(AnswerSource db, Unifiable<Integer> from, Unifiable<Integer> to) {
		return Literal.relation(WeightedRuleLiteralTest.class, "leg")
				.arg("from", from).indexed()
				.arg("to", to).indexed()
				.from(db);
	}

	private static final AnswerStore LEGS = AnswerStore.empty().asserting(Arrays.asList(
			leg(null, lval(1), lval(2)),
			leg(null, lval(2), lval(3)),
			leg(null, lval(1), lval(3)),
			leg(null, lval(3), lval(1))));

	/** A direct leg costs the distance squared, so 1 to 3 is cheaper through 2; the legs form a cycle. */
	private static Literal<?> route(Unifiable<Integer> from, Unifiable<Integer> to) {
		return Literal.relation(WeightedRuleLiteralTest.class, "route")
				.arg("from", from)
				.arg("to", to)
				.solving(priced(from, to)
						.or(defer(() -> {
							Unifiable<Integer> via = lvar();
							return route(from, via).and(priced(via, to));
						})));
	}

	private static Goal priced(Unifiable<Integer> from, Unifiable<Integer> to) {
		return leg(LEGS, from, to).and(
				from.unifies(1).and(to.unifies(2)).and(COST.factor(1L))
						.or(from.unifies(2).and(to.unifies(3)).and(COST.factor(1L)))
						.or(from.unifies(1).and(to.unifies(3)).and(COST.factor(4L)))
						.or(from.unifies(3).and(to.unifies(1)).and(COST.factor(1L))));
	}

	@Test(timeout = 10000)
	public void aPostedRecursiveRuleGivesTheCheapestCostAroundACycle() {
		Unifiable<Integer> to = lvar();
		Unifiable<Integer> read = lvar();

		assertThat(costs(route(lval(1), to).posted(), to))
				.isEqualTo(costs(route(lval(1), read), read))
				.containsExactly("1 at 3", "2 at 1", "3 at 2");
	}

	/** Item 7 at 3 unless the tag is "q", and at 1 when the tag is "a". */
	private static Literal<?> tagged(Unifiable<Integer> item, Unifiable<String> tag) {
		return Literal.relation(WeightedRuleLiteralTest.class, "tagged")
				.arg("item", item)
				.arg("tag", tag)
				.solving(item.unifies(7).and(exclude(tag.unifies("q"))).and(COST.factor(3L))
						.or(item.unifies(7).and(tag.unifies("a")).and(COST.factor(1L))));
	}

	@Test(timeout = 5000)
	public void aPostedRuleWithRegionsAtDifferentCostsGivesEachTagItsOwn() {
		for (String tag : Arrays.asList("a", "b", "q")) {
			Unifiable<Integer> posted = lvar();
			Unifiable<String> postedTag = lvar();
			Unifiable<Integer> read = lvar();
			Unifiable<String> readTag = lvar();

			assertThat(costs(tagged(posted, postedTag).posted().and(postedTag.unifies(tag)), posted))
					.as("tag %s", tag)
					.isEqualTo(costs(tagged(read, readTag).and(readTag.unifies(tag)), read));
		}
		Unifiable<Integer> item = lvar();
		Unifiable<String> tag = lvar();
		assertThat(costs(tagged(item, tag).posted().and(tag.unifies("a")), item)).containsExactly("7 at 1");
	}

	@Test(timeout = 5000)
	public void aPostedStoredLiteralAddsNoCost() {
		Unifiable<Integer> to = lvar();

		assertThat(costs(COST.factor(2L).and(leg(LEGS, lval(1), to).posted()), to))
				.containsExactly("2 at 2", "3 at 2");
	}

	private static External<?> quoted(AnswerSource db, Unifiable<Integer> port) {
		return Literal.relation(WeightedRuleLiteralTest.class, "quoted")
				.arg("port", port)
				.from(db);
	}

	@Test(timeout = 5000)
	public void oneWeightedQueryGivesItsCostsAndItsFactsToStore() {
		Unifiable<Integer> port = lvar();
		List<Row> rows = Query.of(fare(port)).weighted(COST).select(port).rows().collect(Collectors.toList());
		External<?> stored = quoted(null, port);

		List<Long> costs = rows.stream().map(row -> row.value(COST)).sorted().collect(Collectors.toList());
		List<Answer<Relation>> valued = rows.stream().map(stored.facts()::map).collect(Collectors.toList());
		assertThatThrownBy(() -> AnswerStore.empty().asserting(valued))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("unweighted()");
		AnswerStore landed = AnswerStore.empty()
				.asserting(valued.stream().map(Answer::unweighted).collect(Collectors.toList()));

		assertThat(costs).containsExactly(5L, 9L);
		Unifiable<Integer> asked = lvar();
		assertThat(Query.of(quoted(landed, asked)).select(asked).rows()
				.map(row -> row.get(asked)).sorted().collect(Collectors.toList()))
				.containsExactly(1, 2);
	}
}
