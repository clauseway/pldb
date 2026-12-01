package org.clauseway.pldb.relations.literals;

// ABOUTME: An aggregated call over an external relation: it reads as the generated rule, keeps the
// ABOUTME: write face's type, and refuses to be a fact.

import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.solving.Answer;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.relations.Relation;
import org.clauseway.pldb.relations.Schema;

import org.clauseway.vavr.collection.Array;

final class AggregatedExternal<R extends Schema<?>> extends RuleLiteral<R> implements External<R> {

	AggregatedExternal(Relation rel, Array<Unifiable<?>> args, R row, Goal grouping) {
		super(rel, args, row, grouping);
	}

	@Override
	public Answer<Relation> fact() {
		throw new IllegalStateException("fact() over " + getRelation().getName()
				+ ": an aggregated column is not stored — an aggregated row is a question, not a fact");
	}
}
