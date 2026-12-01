package org.clauseway.pldb;

// ABOUTME: An AnswerProducer that drives a goal into an injected Table — the one
// ABOUTME: produce bridge: rule extensions for the constraint side, table supplied
// ABOUTME: by whoever owns the residence.

import static org.clauseway.logic.unification.terms.LVal.lval;

import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.clauseway.functional.Nothing;
import org.clauseway.functional.fibers.Emitter;
import org.clauseway.functional.fibers.Fiber;
import org.clauseway.functional.tuples.Tuple;
import org.clauseway.logic.goals.Conjunction;
import org.clauseway.logic.goals.Goal;
import org.clauseway.logic.goals.Knowledge;
import org.clauseway.logic.tabling.Tabling;
import org.clauseway.logic.solving.Measures;
import org.clauseway.logic.solving.Query;
import org.clauseway.logic.solving.Residues;
import org.clauseway.logic.solving.Call;
import org.clauseway.logic.tabling.table.Table;
import org.clauseway.logic.tabling.table.TableEntry;
import org.clauseway.logic.unification.terms.Unifiable;
import org.clauseway.logic.solving.Answer;
import org.clauseway.pldb.relations.Relation;
import org.clauseway.vavr.collection.Array;
import org.clauseway.vavr.control.Option;

/**
 * The produce face of a rule over an INJECTED table: the anchor is the
 * captured heads — the probe image restates onto the variables the body
 * speaks, the tabled call keys off their resulting bindings (alpha-aligned
 * with goal-side consumption at the same probe), and deliveries image back
 * over them; sound on the clean package because its lineage is disjoint.
 * Residence is the injector's decision: hand in the solve's table and the
 * entry this production fills is the same one every goal-side consumer
 * reads — one production, two readings.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class GoalProducer implements AnswerProducer {

	private final Relation rel;
	private final Goal rule;
	private final Array<Unifiable<?>> heads;
	private final Table table;
	private final Option<Measures> start;

	public static GoalProducer of(Relation rel, Goal rule, List<Unifiable<?>> heads, Table table) {
		return new GoalProducer(rel, rule, Array.ofAll(heads), table, Option.none());
	}

	/** A production inside a solve that computes measures: its derivations start at {@code start}. */
	public static GoalProducer of(Relation rel, Goal rule, List<Unifiable<?>> heads, Table table, Measures start) {
		return new GoalProducer(rel, rule, Array.ofAll(heads), table, Option.some(start));
	}

	/**
	 * The rule's production inside the solve the package belongs to: over
	 * that solve's table, starting where the asking solve's derivations
	 * start — its measures, each at one.
	 */
	public static GoalProducer within(Knowledge pkg, Relation rel, Goal rule, List<Unifiable<?>> heads) {
		Table table = pkg.getStores().get(Table.class)
				.map(Table.class::cast)
				.getOrElseThrow(() -> new IllegalStateException(
						"rule '" + rel.getName() + "' read to its seal outside a solve: no table in the package"));
		return pkg.getStores().get(Measures.class)
				.map(Measures.class::cast)
				.map(running -> of(rel, rule, heads, table, running.one()))
				.getOrElse(() -> of(rel, rule, heads, table));
	}

	@Override
	public Fiber<Nothing> produce(Call<Relation> probe, Emitter<Answer<Relation>> emit) {
		Unifiable<Object> anchor = lval((Object) Tuple.ofAll(heads.map(Unifiable::getObjectTerm).toJavaArray()));
		Goal seeded = Conjunction.of(
				Residues.restate(probe.getArguments(), probe.getResidues(), anchor),
				Tabling.call(rel, Tuple.ofAll(heads.map(Unifiable::getObjectUnifiable).toJavaArray()), () -> rule));
		Query query = Query.of(seeded).tabled(table);
		return start.map(query::slot)
				.getOrElse(query)
				.run()
				.apply(answerPkg -> Answer.capture(rel, answerPkg, anchor).flatMap(emit::emit));
	}

	@Override
	public long estimate(Call<Relation> probe) {
		TableEntry sealed = table.findSealedSubsumer(
				Call.of(rel, probe.getArguments(), probe.getResidues()));
		return sealed != null ? sealed.getAnswerCount() : Long.MAX_VALUE;
	}

	@Override
	public String id() {
		return "rule:" + rel.getName();
	}

	@Override
	public String toString() {
		return id();
	}
}
