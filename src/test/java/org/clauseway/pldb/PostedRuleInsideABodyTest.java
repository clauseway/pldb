package org.clauseway.pldb;

// ABOUTME: Conditional answers crossing a tabled body: read bare through recursion,
// ABOUTME: and read by a posted rule whose reader starts from a package without the body's stamp.

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.clauseway.logic.goals.Goal.defer;
import static org.clauseway.logic.nogoods.Exclusion.exclude;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.inmemory.AnswerStore;
import org.clauseway.pldb.relations.literals.External;
import org.clauseway.pldb.relations.literals.Literal;
import org.junit.Test;

public class PostedRuleInsideABodyTest {

	private static External<?> edge(AnswerSource db, Unifiable<Integer> src, Unifiable<Integer> dst) {
		return Literal.relation(PostedRuleInsideABodyTest.class, "edge")
				.arg("src", src).indexed()
				.arg("dst", dst).indexed()
				.from(db);
	}

	private static final AnswerStore CHAIN = AnswerStore.empty()
			.asserting(Arrays.asList(
					edge(null, lval(1), lval(2)),
					edge(null, lval(2), lval(3)),
					edge(null, lval(3), lval(4))));

	/** reach(x, y, t) :- edge(x, y), t != "q" ; reach(x, z, t), edge(z, y) — every answer is conditional on t. */
	private static Literal<?> reach(Unifiable<Integer> x, Unifiable<Integer> y, Unifiable<String> t) {
		return Literal.relation(PostedRuleInsideABodyTest.class, "reach")
				.arg("from", x)
				.arg("to", y)
				.arg("tag", t)
				.solving(edge(CHAIN, x, y).and(exclude(t.unifies("q")))
						.or(defer(() -> {
							Unifiable<Integer> z = lvar();
							return reach(x, z, t).and(edge(CHAIN, z, y));
						})));
	}

	/** guarded(i, t) :- i = 7, t != "q" ; i = 8, t = "a". */
	private static Literal<?> guarded(Unifiable<Integer> i, Unifiable<String> t) {
		return Literal.relation(PostedRuleInsideABodyTest.class, "guarded")
				.arg("item", i)
				.arg("tag", t)
				.solving(i.unifies(7).and(exclude(t.unifies("q")))
						.or(i.unifies(8).and(t.unifies("a"))));
	}

	/** outer(t) :- i = 7, guarded(i, t) — the inner rule read bare, or posted. */
	private static Literal<?> outer(boolean posted, Unifiable<String> t) {
		return Literal.relation(PostedRuleInsideABodyTest.class, posted ? "outerPosted" : "outerBare")
				.arg("tag", t)
				.solving(defer(() -> {
					Unifiable<Integer> i = lvar();
					Literal<?> inner = guarded(i, t);
					return i.unifies(7).and(posted ? (Goal) inner.posted() : inner);
				}));
	}

	/** a(x) :- x = 1 ; POSTED b(x).   b(x) :- a(x). */
	private static Literal<?> a(Unifiable<Integer> x) {
		return Literal.relation(PostedRuleInsideABodyTest.class, "a")
				.arg("x", x)
				.solving(x.unifies(1).or(defer(() -> (Goal) b(x).posted())));
	}

	private static Literal<?> b(Unifiable<Integer> x) {
		return Literal.relation(PostedRuleInsideABodyTest.class, "b")
				.arg("x", x)
				.solving(defer(() -> a(x)));
	}

	private static List<String> answers(Goal g, Unifiable<?> out) {
		return Query.of(g).solve(out).map(Object::toString).sorted().collect(Collectors.toList());
	}

	@Test(timeout = 5000)
	public void conditionalAnswersFeedRecursionThroughABareRule() {
		// the recursive call reads from inside the rule's own body: it must
		// receive each conditional answer as it arrives, or the closure stops
		// at the first edge
		Unifiable<Integer> y = lvar();
		assertThat(answers(reach(lval(1), y, lval("z")), y)).containsExactly("{2}", "{3}", "{4}");
		Unifiable<Integer> y2 = lvar();
		assertThat(answers(reach(lval(1), y2, lval("q")), y2)).isEmpty();
		Unifiable<Integer> y3 = lvar();
		Unifiable<String> t3 = lvar();
		assertThat(answers(reach(lval(1), y3, t3).and(t3.unifies("z")), y3))
				.containsExactly("{2}", "{3}", "{4}");
	}

	@Test(timeout = 5000)
	public void aPostedRuleInsideABodyAgreesWithTheBareReading() {
		// the posted reader starts from a package that does not carry the
		// enclosing body's stamp, and the inner answer is conditional
		Unifiable<String> bare = lvar();
		Unifiable<String> posted = lvar();
		assertThat(answers(outer(true, posted), posted))
				.isEqualTo(answers(outer(false, bare), bare))
				.containsExactly("_.0 : ¬(_.0 ≡ {q})");
	}

	@Test(timeout = 8000)
	public void aPostedRuleThatReadsItsEnclosingRuleIsRefusedByName() {
		// a's body waits for b's seal, b's body reads a: the posted reader
		// awaits a seal its own enclosing production holds open
		Unifiable<Integer> x = lvar();
		assertThatThrownBy(() -> answers(a(x), x))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("blocked at unsealed")
				.hasMessageContaining("TableParkingPropagatorProduction")
				.hasMessageContaining("name=a")
				.hasMessageContaining("name=b");
	}
}
