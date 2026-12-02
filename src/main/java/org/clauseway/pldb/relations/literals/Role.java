package org.clauseway.pldb.relations.literals;

// ABOUTME: What a call asks of one column of its relation, read from the value the caller put there:
// ABOUTME: group by it, ignore it, or aggregate it.

import java.util.Optional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.relations.Aggregating;

/**
 * A column that holds a variable or a value is a group column. A column
 * that holds {@code ignored()} is ignored. A column that holds an
 * aggregation marker is aggregated, unless the marker's result is
 * {@code ignored()}: an aggregation nobody reads asks only whether the
 * group has a row, which is what an ignored column asks.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
final class Role {

	private final boolean ignored;
	private final Optional<Aggregating<?, ?>> aggregation;

	/** The role of the column that holds the value. The markers in it are claimed: the first head a marker appears in owns it. */
	static Role claimed(Unifiable<?> value) {
		Optional<Aggregating<?, ?>> marker = Optional.of(value)
				.filter(Aggregating.class::isInstance)
				.<Aggregating<?, ?>> map(Aggregating.class::cast)
				.filter(Aggregating::claim);
		boolean unread = marker.map(Aggregating::getResult).map(Projection::claimed).orElse(false);
		return new Role(unread || Projection.claimed(value), marker.filter(read -> !unread));
	}

	boolean isIgnored() {
		return ignored;
	}

	boolean isGroup() {
		return !ignored && !aggregation.isPresent();
	}

	Optional<Aggregating<?, ?>> aggregation() {
		return aggregation;
	}
}
