package org.clauseway.pldb;

// ABOUTME: A rule literal inside a weighted query: the value its body states reaches
// ABOUTME: the row whether the literal is read or posted, and an exclusion adds none.

import static org.assertj.core.api.Assertions.assertThat;
import static org.clauseway.logic.nogoods.Exclusion.exclude;
import static org.clauseway.logic.unification.terms.LVar.lvar;

import java.util.List;
import java.util.stream.Collectors;
import org.clauseway.functional.algebra.Semirings;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.solving.Measure;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.unification.terms.Unifiable;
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
}
