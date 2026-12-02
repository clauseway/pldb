package org.clauseway.pldb.relations.literals;

// ABOUTME: The head of the rule a builder generates for a call that holds markers: the relation the
// ABOUTME: call becomes and its arguments, from the role of each column of the full relation.

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.StreamSupport;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.relations.Ignored;
import org.clauseway.pldb.relations.Property;
import org.clauseway.pldb.relations.Relation;
import org.clauseway.pldb.relations.RelationN;
import org.clauseway.pldb.relations.Schema;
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

	/** The role of each column of the full relation, in the order of its columns. */
	final List<Role> roles;

	static Builder builder(String namespace, String name) {
		return new Builder(namespace, name);
	}

	/**
	 * The head as it is written, column by column. A column's markers are
	 * claimed when the column is given, before the body of the literal is
	 * built, so the first head a marker appears in owns it. The head is
	 * built when the columns are complete, with their flags.
	 */
	@RequiredArgsConstructor
	static final class Builder {
		@Getter
		private final String namespace;
		@Getter
		private final String name;
		private final List<Role> roles = new ArrayList<>();

		/** The named column holds the value: its markers are claimed and its role is kept. */
		Builder claim(String column, Unifiable<?> value) {
			roles.add(Role.claimed(name, column, value));
			return this;
		}

		/** The head the roles leave; empty when every column is a group column and the full literal is the literal. */
		<S extends Schema<?>> Optional<GeneratedHead> build(S schema) {
			if (roles.stream().allMatch(Role::isGroup)) {
				return Optional.empty();
			}
			List<Property<?>> columns = schema.columns();
			List<Unifiable<?>> values = StreamSupport.stream(schema.keys().spliterator(), false)
					.collect(Collectors.toList());
			IntStream.range(0, columns.size())
					.filter(position -> columns.get(position).isGround())
					.filter(position -> !member(position, columns, values).isPresent())
					.mapToObj(position -> columns.get(position).getName())
					.findFirst()
					.ifPresent(column -> {
						throw new IllegalStateException("relation '" + name + "': column '" + column
								+ "' is ground — an input cannot be projected away");
					});
			List<Member> members = IntStream.range(0, columns.size())
					.mapToObj(position -> member(position, columns, values))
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
					roles.stream().anyMatch(role -> role.aggregation().isPresent()),
					roles));
		}

		private Optional<Member> member(int position, List<Property<?>> columns, List<Unifiable<?>> values) {
			return roles.get(position).member(columns.get(position), values.get(position));
		}
	}
}
