package org.clauseway.pldb.relations.literals;

// ABOUTME: A literal kind as the production of its relation's rows: what a reader drains when it needs
// ABOUTME: the rows complete, whichever way the kind answers.

import org.clauseway.logic.goals.Knowledge;
import org.clauseway.pldb.AnswerProducer;

interface Producing {

	/** The production of this literal's relation inside the solve the package belongs to. */
	AnswerProducer producer(Knowledge pkg);
}
