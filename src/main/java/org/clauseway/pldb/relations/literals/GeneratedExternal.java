package org.clauseway.pldb.relations.literals;

// ABOUTME: A literal over an external relation whose call holds markers: it reads as the generated
// ABOUTME: rule, prices as the full literal, keeps the write face's type, and refuses to be a fact.

import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.solving.Answer;
import org.clauseway.logic.unification.Substitutions;
import org.clauseway.pldb.relations.Relation;
import org.clauseway.pldb.relations.Schema;

final class GeneratedExternal<R extends Schema<?>> extends RuleLiteral<R> implements External<R> {

	private final External<R> full;
	private final boolean aggregated;

	/** The generated head, the full literal the call is over, and the body the generated rule has. */
	GeneratedExternal(GeneratedHead head, R row, External<R> full, Goal body) {
		super(head.relation, head.args, row, body);
		this.full = full;
		this.aggregated = head.aggregated;
	}

	/**
	 * The generated rule's body reads the one literal the call is over, so
	 * the planner prices it by that literal's probe, the marked columns
	 * free — not at the maximum an opaque rule body earns. An aggregated
	 * call gives at most as many rows as it reads.
	 */
	@Override
	public long answers(Substitutions s) {
		return full.answers(s);
	}

	@Override
	public Answer<Relation> fact() {
		String kind = aggregated ? "an aggregated" : "a projected";
		throw new IllegalStateException("fact() over " + getRelation().getName()
				+ ": " + kind + " column is not stored — " + kind + " row is a question, not a fact");
	}
}
