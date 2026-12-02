package org.clauseway.pldb.relations.literals;

// ABOUTME: The head of the rule a builder generates for a call that holds markers: the relation the
// ABOUTME: call becomes and its arguments, from the role of each column of the full relation.

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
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
 *
 * <p>An aggregated column stays in the head as its result. The head is
 * the same for a projection and for an aggregation; the two differ in
 * the body the generated rule gets.
 */
@RequiredArgsConstructor
final class GeneratedHead {

	/** The generated relation: the full relation's name with what the call asks of its columns. */
	final Relation relation;
	final Array<Unifiable<?>> args;
	/** Whether a column of the call is aggregated: the generated rule then waits for the full relation. */
	final boolean aggregated;

	/** One column of a generated head with the argument the call holds there. */
	@RequiredArgsConstructor
	static final class Member {
		final Property<?> column;
		final Unifiable<?> argument;
	}

	/** The head the roles leave; empty when every column is a group column and the full literal is the literal. */
	static Optional<GeneratedHead> of(String namespace, String name, List<Property<?>> columns,
			List<Unifiable<?>> values, List<Role> roles) {
		if (roles.stream().allMatch(Role::isGroup)) {
			return Optional.empty();
		}
		IntStream.range(0, columns.size())
				.filter(position -> columns.get(position).isGround())
				.filter(position -> !roles.get(position).member(columns.get(position), values.get(position)).isPresent())
				.mapToObj(position -> columns.get(position).getName())
				.findFirst()
				.ifPresent(column -> {
					throw new IllegalStateException("relation '" + name + "': column '" + column
							+ "' is ground — an input cannot be projected away");
				});
		List<Member> members = IntStream.range(0, columns.size())
				.mapToObj(position -> roles.get(position).member(columns.get(position), values.get(position)))
				.filter(Optional::isPresent)
				.map(Optional::get)
				.collect(Collectors.toList());
		String names = IntStream.range(0, columns.size())
				.mapToObj(position -> roles.get(position).named(columns.get(position)))
				.filter(Optional::isPresent)
				.map(Optional::get)
				.collect(Collectors.joining(","));
		return Optional.of(new GeneratedHead(
				RelationN.of(namespace, name + "[" + names + "]",
						members.stream().map(member -> member.column).toArray(Property<?>[]::new)),
				Array.ofAll(members.stream().<Unifiable<?>> map(member -> member.argument).collect(Collectors.toList())),
				roles.stream().anyMatch(role -> role.aggregation().isPresent())));
	}
}
