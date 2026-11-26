package org.clauseway.pldb.constraints;

// ABOUTME: How a posted record grounds as an answer leaves, read off its live rows:
// ABOUTME: no row fails, an entailed row imposes nothing, other rows are the alternatives.

import static org.assertj.core.api.Assertions.assertThat;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.logic.constraints.store.Revision;
import org.clauseway.logic.constraints.store.Theory;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.solving.Answer;
import org.clauseway.logic.unification.terms.Term;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.AnswerSource;
import org.clauseway.pldb.inmemory.AnswerStore;
import org.clauseway.pldb.relations.Relation;
import org.clauseway.pldb.relations.literals.External;
import org.clauseway.pldb.relations.literals.Literal;
import org.clauseway.vavr.collection.Array;
import org.junit.Test;

public class ExtensionGroundingTest {

	private static External<?> r(AnswerSource db, Unifiable<Integer> item, Unifiable<String> tag) {
		return Literal.relation(ExtensionGroundingTest.class, "r")
				.arg("item", item).indexed()
				.arg("tag", tag).indexed()
				.from(db);
	}

	private static final Relation REL = r(null, lvar(), lvar()).getRelation();

	private static final AnswerStore STORED = AnswerStore.empty()
			.asserting(Arrays.asList(
					r(null, lval(1), lval("a")),
					r(null, lval(2), lval("b"))));

	private static final Theory<TableConstraints> RETIRED = Theory.empty();

	private static Array<Term<?>> bothFree() {
		return Array.of(lvar(), lvar());
	}

	/** The stored rows compatible with the walked terms. */
	private static Stream<Answer<Relation>> stored(Array<Term<?>> walked) {
		Iterable<Answer<Relation>> answers =
				STORED.answers(Extension.probe(Knowledge.empty(), REL, walked).ground());
		return StreamSupport.stream(answers.spliterator(), false);
	}

	/** A row with no value in either cell and no condition: it holds of every pair. */
	private static Answer<Relation> holdsOfEverything() {
		return Answer.capture(REL, Knowledge.empty(), lval(Tuple.of(lvar(), lvar()))).ground();
	}

	private static Revision grounding(Array<Term<?>> walked, Stream<Answer<Relation>> answers) {
		List<Extension.Row> live = Extension.live(walked,
				Extension.fold(answers.collect(Collectors.toList())), RETIRED);
		return Extension.grounding(live, walked, RETIRED);
	}

	private static String read(Revision revision) {
		return revision.match(
				() -> "fail",
				() -> "unchanged",
				updated -> updated.constraint().getTheory().equals(RETIRED) ?
						"retired with " + updated.suspensions().size() + " run" :
						"another theory");
	}

	@Test
	public void noLiveRowFailsTheBranch() {
		assertThat(read(grounding(bothFree(), Stream.empty()))).isEqualTo("fail");
	}

	@Test
	public void theLiveRowsAreTheAlternativesAndTheRecordIsGone() {
		Array<Term<?>> walked = bothFree();

		assertThat(read(grounding(walked, stored(walked)))).isEqualTo("retired with 1 run");
	}

	@Test
	public void anEntailedRowLeavesNothingToImpose() {
		Array<Term<?>> walked = bothFree();

		assertThat(read(grounding(walked, Stream.concat(stored(walked), Stream.of(holdsOfEverything())))))
				.isEqualTo("retired with 0 run");
	}
}
