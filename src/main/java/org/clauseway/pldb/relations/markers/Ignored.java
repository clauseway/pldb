package org.clauseway.pldb.relations.markers;

// ABOUTME: The ignored-column marker: an ∃-projected column stated inline — a real
// ABOUTME: fresh variable everywhere except the builder, which sees the wrapper.

import org.clauseway.logic.unification.terms.Unifiable;

/**
 * A column the caller ∃-projects away, stated at the call site. The
 * marker IS a fresh variable — every term door delegates to one, so
 * inside a rule body it joins like any lvar — and only the builder
 * reads the wrapper type: a marked column drops out of the literal's
 * head into a generated projection rule, whose tabled cell folds
 * duplicates (set semantics) and whose posted form makes
 * {@code exclude} an honest ¬∃. Fresh per call: two markers never
 * couple. Outside any literal it refuses at the first walk.
 */
public final class Ignored<T> extends MagicVar<T> {

	private Ignored() {
	}

	@Override
	protected String unclaimed() {
		return "an ignored() marker no literal claimed — a projection is a literal's column, not a variable";
	}

	public static <T> Unifiable<T> ignored() {
		return new Ignored<>();
	}
}
