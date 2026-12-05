package org.clauseway.pldb.relations.literals;

// ABOUTME: The head of the rule a builder generates for a call that holds markers: the relation the
// ABOUTME: call becomes and its arguments, from the role of each column of the full relation.

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.StreamSupport;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.relations.markers.Ignored;
import org.clauseway.pldb.relations.markers.Owner;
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

	/** The role of each column of the full relation, in the order of its columns. */
	final List<Role> roles;

	static Builder builder(String namespace, String name) {
		return new Builder(namespace, name, new Owner("literal '" + name + "'"));
	}

	/**
	 * The head of one literal as it is written. A column's markers are
	 * claimed for this literal when the column is given, before the body
	 * of the literal is built, so the first head a marker appears in owns
	 * it. The head is built when the columns are complete, with their
	 * flags: the role of each column is read then, from the value it
	 * holds and from whose the marker in it is.
	 */
	@RequiredArgsConstructor
	static final class Builder {
		@Getter
		private final String namespace;
		@Getter
		private final String name;
		private final Owner owner;

		/** The named column holds the value: its markers are claimed for this literal. */
		Builder claim(String column, Unifiable<?> value) {
			Role.claim(owner, name, column, value);
			return this;
		}

		/** The head the roles leave; empty when every column is a group column and the full literal is the literal. */
		<S extends Schema<?>> Optional<GeneratedHead> build(S schema) {
			List<Role> roles = StreamSupport.stream(schema.keys().spliterator(), false)
					.map(value -> Role.of(owner, value))
					.collect(Collectors.toList());
			if (roles.stream().allMatch(Role::isGroup)) {
				return Optional.empty();
			}
			List<Property<?>> columns = schema.columns();
			verifyNoGroundIgnoredColumns(columns, roles);
			List<Unifiable<?>> headArguments = roles.stream()
					.map(Role::headArgument)
					.filter(Optional::isPresent)
					.map(Optional::get)
					.collect(Collectors.toList());
			return Optional.of(new GeneratedHead(
					RelationN.of(namespace, getName(columns, roles), getHeadColumns(columns, roles)),
					Array.ofAll(headArguments),
					roles.stream().anyMatch(role -> role.aggregation().isPresent()),
					roles));
		}

		private String getName(List<Property<?>> columns, List<Role> roles) {
			return name + "[" +
					IntStream.range(0, columns.size())
							.mapToObj(position -> roles.get(position).named(columns.get(position)))
							.filter(Optional::isPresent)
							.map(Optional::get)
							.collect(Collectors.joining(",")) +
					"]";
		}

		private Property<?>[] getHeadColumns(List<Property<?>> columns, List<Role> roles) {
			return IntStream.range(0, columns.size())
					.mapToObj(position -> roles.get(position).headColumn(columns.get(position)))
					.filter(Optional::isPresent)
					.map(Optional::get)
					.toArray(Property<?>[]::new);
		}

		private void verifyNoGroundIgnoredColumns(List<Property<?>> columns, List<Role> roles) {
			IntStream.range(0, columns.size())
					.filter(position -> columns.get(position).isGround())
					.filter(position -> !roles.get(position).headArgument().isPresent())
					.mapToObj(position -> columns.get(position).getName())
					.findFirst()
					.ifPresent(column -> {
						throw new IllegalStateException("relation '" + name + "': column '" + column
								+ "' is ground — an input cannot be projected away");
					});
		}
	}
}
