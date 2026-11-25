package org.clauseway.pldb;

// ABOUTME: Grounding a posted literal as the answer leaves reads its source once,
// ABOUTME: whatever the number of rows: once at the post and once at the grounding.

import static org.assertj.core.api.Assertions.assertThat;
import static org.clauseway.logic.unification.terms.LVal.lval;
import static org.clauseway.logic.unification.terms.LVar.lvar;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.solving.Answer;
import org.clauseway.logic.solving.Call;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.inmemory.AnswerStore;
import org.clauseway.pldb.relations.Relation;
import org.clauseway.pldb.relations.literals.External;
import org.clauseway.pldb.relations.literals.Literal;
import org.junit.Test;

public class PostedGroundingReadsTest {

	private static External<?> leg(AnswerSource db, Unifiable<Integer> from, Unifiable<Integer> to) {
		return Literal.relation(PostedGroundingReadsTest.class, "leg")
				.arg("from", from).indexed()
				.arg("to", to).indexed()
				.from(db);
	}

	/** A chain of {@code legs} legs, 0 to 1 to 2 and on, counting every read of the source. */
	private static AnswerSource chain(int legs, AtomicLong reads) {
		List<External<?>> facts = IntStream.range(0, legs)
				.mapToObj(i -> leg(null, lval(i), lval(i + 1)))
				.collect(Collectors.toList());
		AnswerStore inner = AnswerStore.empty().asserting(facts);
		return new AnswerSource() {
			@Override
			public Iterable<Answer<Relation>> answers(Call<Relation> probe) {
				reads.incrementAndGet();
				return inner.answers(probe);
			}

			@Override
			public long estimate(Call<Relation> probe) {
				return inner.estimate(probe);
			}
		};
	}

	private static long readsToAnswer(int legs, Function<AnswerSource, Goal> goal,
			Unifiable<Integer> out, int answers) {
		AtomicLong reads = new AtomicLong();
		assertThat(Query.of(goal.apply(chain(legs, reads))).select(out).rows().count()).isEqualTo(answers);
		return reads.get();
	}

	@Test(timeout = 5000)
	public void aLonePostedLiteralIsReadAtThePostAndAtTheGrounding() {
		IntStream.of(10, 40).forEach(legs -> {
			Unifiable<Integer> from = lvar();

			assertThat(readsToAnswer(legs, db -> leg(db, from, lvar()).posted(), from, legs))
					.as("%d legs", legs)
					.isEqualTo(2);
		});
	}

	private static long readsToJoin(int legs) {
		Unifiable<Integer> from = lvar();
		Unifiable<Integer> via = lvar();
		return readsToAnswer(legs,
				db -> leg(db, from, via).posted().and(leg(db, via, lvar()).posted()), from, legs - 1);
	}

	@Test(timeout = 5000)
	public void aJoinedPostedLiteralIsReadOnceMoreForEachRowOfTheOther() {
		// the posts and the narrowing they trade read the same number of times whatever the size;
		// after one literal grounds, the other is read once under each of its rows
		assertThat(readsToJoin(40) - readsToJoin(10)).isEqualTo(30);
	}
}
