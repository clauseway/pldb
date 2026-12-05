package org.clauseway.pldb.relations.markers;

// ABOUTME: The one consumer a marker variable belongs to: a literal being written, or a codec
// ABOUTME: registration. Two owners are never equal.

import lombok.RequiredArgsConstructor;

/**
 * Who claimed a {@link MagicVar}. An owner is compared by identity: two
 * literals of one relation are two owners, so a marker written into the
 * first is not the second's. It says what it is for a refusal.
 */
@RequiredArgsConstructor
public final class Owner {

	private final String description;

	@Override
	public String toString() {
		return description;
	}
}
