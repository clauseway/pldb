package org.clauseway.pldb.relations.literals;

// ABOUTME: The literal's builder as a chain of staged types: the relation named, then its row — typed, or
// ABOUTME: anonymous column by column — then the backend. Each step's type offers only what may follow it.

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.pldb.AnswerProducer;
import org.clauseway.pldb.AnswerSource;
import org.clauseway.pldb.relations.Property;
import org.clauseway.pldb.relations.Relation;
import org.clauseway.pldb.relations.RelationN;
import org.clauseway.pldb.relations.Schema;
import org.clauseway.vavr.collection.Array;

/**
 * The front door, one legal step at a time: relation first, row next,
 * backend last. {@link Literal#relation} opens one; this type is the
 * first step, {@link Columns} and {@link Backend} the next. A flag
 * before a column, a column after a typed row, or a literal with no
 * backend is unrepresentable rather than refused.
 */
public interface LiteralBuilder {

	/** The row the literal is over: its columns are the head, its keys the arguments. */
	<T extends Schema<?>> Backend<T> schema(T row);

	/** The first column of an anonymous row, named on the literal itself. */
	Columns arg(String column, Unifiable<?> value);

	/** The relation named, its row not yet given. */
	static LiteralBuilder of(String namespace, String name) {
		return new Named(namespace, name);
	}

	/** An anonymous row on its literal: another column, a flag on the last one named, or the backend. */
	interface Columns extends Backend<Schema.Anonymous> {

		Columns arg(String column, Unifiable<?> value);

		/** Marks the LAST declared column. */
		Columns indexed();

		/** Marks the LAST declared column as an input: free at application is a caller error. */
		Columns ground();
	}

	/**
	 * The last step picks the kind: {@link #from} enumerates a source,
	 * {@link #produced} streams a producer, {@link #solving} tables a rule
	 * in the solve. A half-built literal is not a goal, so applying one is
	 * unrepresentable.
	 */
	interface Backend<S extends Schema<?>> {

		External<S> from(AnswerSource source);

		External<S> produced(AnswerProducer producer);

		Literal<S> solving(Goal body);
	}

	/**
	 * The relation named, its row not yet given. A row's markers are
	 * claimed as the row arrives — the typed row whole, the anonymous one
	 * column by column — and never at the terminal: the row is in hand
	 * before the body expression is built, so the head owns a projection
	 * and the body sees the marker as the one join variable it delegates
	 * to.
	 */
	@RequiredArgsConstructor
	final class Named implements LiteralBuilder {
		private final String namespace;
		private final String name;

		@Override
		public <T extends Schema<?>> Backend<T> schema(T row) {
			Markers markers = new Markers(name);
			Iterator<? extends Unifiable<?>> keys = row.keys().iterator();
			row.columns().forEach(column -> markers.claim(column.getName(), keys.next()));
			return new Builder<>(namespace, name, row, markers);
		}

		@Override
		public Columns arg(String column, Unifiable<?> value) {
			return new Inline(namespace, name, column, value);
		}
	}

	/** An anonymous row accumulating on its literal; the terminal builds the row and hands it on. */
	final class Inline implements Columns {
		private final String namespace;
		private final String name;
		private final Markers markers;
		private Schema.Columns row;

		private Inline(String namespace, String name, String column, Unifiable<?> value) {
			this.namespace = namespace;
			this.name = name;
			this.markers = new Markers(name);
			this.row = Schema.builder().arg(column, value);
			markers.claim(column, value);
		}

		@Override
		public Columns arg(String column, Unifiable<?> value) {
			row = row.arg(column, value);
			markers.claim(column, value);
			return this;
		}

		@Override
		public Columns indexed() {
			row = row.indexed();
			return this;
		}

		@Override
		public Columns ground() {
			row = row.ground();
			return this;
		}

		@Override
		public External<Schema.Anonymous> from(AnswerSource source) {
			return built().from(source);
		}

		@Override
		public External<Schema.Anonymous> produced(AnswerProducer producer) {
			return built().produced(producer);
		}

		@Override
		public Literal<Schema.Anonymous> solving(Goal body) {
			return built().solving(body);
		}

		private Builder<Schema.Anonymous> built() {
			return new Builder<>(namespace, name, row.build(), markers);
		}
	}

	/** The role of each column of a head, in the order of the columns. */
	@RequiredArgsConstructor
	final class Markers {
		private final String relation;
		private final List<Role> roles = new ArrayList<>();

		private void claim(String column, Unifiable<?> value) {
			roles.add(Role.claimed(relation, column, value));
		}

		private boolean isAggregate() {
			return roles.stream().anyMatch(role -> role.aggregation().isPresent());
		}
	}

	/** A row in hand, its markers claimed: the columns over the keys, awaiting the backend. */
	final class Builder<S extends Schema<?>> implements Backend<S> {
		private final String namespace;
		private final String name;
		private final S schema;
		private final List<Property<?>> columns = new ArrayList<>();
		private final List<Unifiable<?>> values = new ArrayList<>();
		private final Markers markers;

		private Builder(String namespace, String name, S schema, Markers markers) {
			this.namespace = namespace;
			this.name = name;
			this.schema = schema;
			this.markers = markers;
			Iterator<? extends Unifiable<?>> keys = schema.keys().iterator();
			for (Property<?> column : schema.columns()) {
				columns.add(column);
				values.add(keys.next());
			}
		}

		@Override
		public External<S> from(AnswerSource source) {
			return marked(new SourceLiteral<>(relation(), Array.ofAll(values), schema, source),
					full -> full,
					(kept, full) -> new ProjectedExternal<>(kept.rel, kept.args, schema, full),
					grouping -> new AggregatedExternal<>(grouping.relation(), grouping.args(), schema, grouping));
		}

		@Override
		public External<S> produced(AnswerProducer producer) {
			return marked(new ProducerLiteral<>(relation(), Array.ofAll(values), schema, producer),
					full -> full,
					(kept, full) -> new ProjectedExternal<>(kept.rel, kept.args, schema, full),
					grouping -> new AggregatedExternal<>(grouping.relation(), grouping.args(), schema, grouping));
		}

		@Override
		public Literal<S> solving(Goal body) {
			return marked(new RuleLiteral<>(relation(), Array.ofAll(values), schema, body),
					full -> full,
					(kept, full) -> new RuleLiteral<>(kept.rel, kept.args, schema, full),
					grouping -> new RuleLiteral<>(grouping.relation(), grouping.args(), schema, grouping));
		}

		/**
		 * What the call is, by the markers its head claimed: the full literal
		 * with none; the projecting literal with ignored() alone; the
		 * aggregating literal with any aggregation marker, which handles the
		 * ignored() columns of the same call itself.
		 */
		private <F extends Literal<S>, L> L marked(F full,
				Function<F, L> plain,
				BiFunction<Projection.Kept, F, L> projecting,
				Function<Grouping, L> aggregating) {
			if (markers.isAggregate()) {
				return aggregating.apply(new Grouping(namespace, full, markers.roles));
			}
			return kept().map(kept -> projecting.apply(kept, full)).orElseGet(() -> plain.apply(full));
		}

		private Relation relation() {
			return RelationN.of(namespace, name, columns.toArray(new Property<?>[0]));
		}

		/** The head without the projected columns, if any member carries a marker. */
		private Optional<Projection.Kept> kept() {
			return Projection.kept(namespace, name, columns, values, markers.roles);
		}
	}
}
