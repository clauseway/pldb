package org.clauseway.pldb.relations.literals;

// ABOUTME: The projection a literal's builder applies: the ignored() markers among a row's keys, claimed
// ABOUTME: by the first head they appear in, and the head that remains once those columns drop out of it.

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.clauseway.logic.unification.MiniKanren;
import org.clauseway.logic.unification.structures.LOption;
import org.clauseway.logic.unification.terms.Term;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.relations.Ignored;
import org.clauseway.pldb.relations.Property;
import org.clauseway.pldb.relations.Relation;
import org.clauseway.pldb.relations.RelationN;
import org.clauseway.vavr.collection.Array;

/**
 * A {@link Ignored} column drops out of the head into a GENERATED
 * projection rule over the full literal — the tabled cell folds
 * duplicates (∃-projection is set semantics), the posted form makes
 * {@code exclude} an honest ¬∃, and inside the body the marker is an
 * ordinary fresh variable. A projected column marked ground() refuses:
 * an input cannot be projected away.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class Projection {

	/** The head a projection keeps: relation and arguments without the projected columns. */
	static final class Kept {
		final Relation rel;
		final Array<Unifiable<?>> args;

		Kept(Relation rel, Array<Unifiable<?>> args) {
			this.rel = rel;
			this.args = args;
		}
	}

	/** The projection marker at the arg, or one level inside a some(): present, don't care. */
	static Optional<Ignored<?>> marker(Term<?> value) {
		if (value instanceof Ignored) {
			return Optional.of((Ignored<?>) value);
		}
		return value.asVal()
				.flatMap(MiniKanren::asLOption)
				.filter(option -> !option.isNone())
				.map(LOption::getValue)
				.filter(Ignored.class::isInstance)
				.map(inner -> (Ignored<?>) inner);
	}

	/** Whether the value is a marker this head now owns: the first head a marker appears in claims it. */
	static boolean claimed(Unifiable<?> value) {
		return marker(value).map(Ignored::claim).orElse(false);
	}

	/** The head without the projected columns; empty when nothing is projected and the full literal is the literal. */
	static Optional<Kept> kept(String namespace, String name, List<Property<?>> columns, List<Unifiable<?>> values,
			List<Role> roles) {
		List<Property<?>> keptColumns = new ArrayList<>();
		List<Unifiable<?>> keptValues = new ArrayList<>();
		StringBuilder keptNames = new StringBuilder();
		for (int i = 0; i < values.size(); i++) {
			if (roles.get(i).isIgnored()) {
				if (columns.get(i).isGround()) {
					throw new IllegalStateException("relation '" + name + "': column '"
							+ columns.get(i).getName() + "' is ground — an input cannot be projected away");
				}
				continue;
			}
			keptColumns.add(columns.get(i));
			keptValues.add(values.get(i));
			keptNames.append(keptNames.length() == 0 ? "" : ",").append(columns.get(i).getName());
		}
		if (keptColumns.size() == values.size()) {
			return Optional.empty();
		}
		return Optional.of(new Kept(
				RelationN.of(namespace, name + "[" + keptNames + Role.present(columns, roles) + "]",
						keptColumns.toArray(new Property<?>[0])),
				Array.ofAll(keptValues)));
	}
}
