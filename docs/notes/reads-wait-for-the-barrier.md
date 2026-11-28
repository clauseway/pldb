# A read of a source is collected by the parking pass and made at the barrier

- **status**: argued — a design conversation (November 26–27 2026),
  nothing built. One defect in what exists is measured
- **evidence held**:
  - **measurement** (November 27 2026, logic branch
    `remove-closed-mode`): a scratch probe, since deleted. The goal is
    a disjunction of two alternatives that count their runs, then
    `dom(x, 1..5)`, then `exclude(dom(x, 2..4))`. Without an optimizer
    the alternatives run 2 times. With `ParkingOptimizer` they run 4
    times. With the exclusion removed they run 2 times under both. The
    answers are the same in all four runs;
  - **measurement** (November 26 2026, pldb branch
    `one-condition-cell`): two joined posted literals over an in-memory
    relation of four rows make 7 + (n − 1) reads, n being the rows
    branched at grounding;
  - **a search of the applications** (November 27 2026): no main
    source of cargo, library or the tutorial writes `.posted()`;
    library calls `exclude(` 11 times and the tutorial 5; no
    application calls `optimized(...)`;
  - **a reading** of `Optimizer`, `ParkingOptimizer`, `Parking`,
    `Parked`, `Barrier`, `OrderingOptimizer`, `Exclusion`, `Postable`,
    `Trial.imposed`, `Subsolve`, `Tabling.produce`, `Query` and pldb's
    `Literal`;
  - **a web search** for prior art (November 26–27 2026), listed at
    the end.
  Everything else is derivation. The sections "What it costs" and
  "Tabling" were not run
- **imports**: Barrier, Parking, Posting, enforce, probe, Support,
  AnswerSource. Used in the sense the code gives them and not in the
  glossary: bare literal or goal reading (a literal applied as a goal;
  it reads and forks where it stands), posted literal or posting
  reading (`literal.posted()`; it leaves a record that forks at
  grounding), trial, scratch, segment (the goals between two
  barriers). Coined here: **side computation** (a search opened to
  answer one question about a package and then discarded) and **set
  aside** (taken from the javadoc of `Subsolve`)
- **obligations**:
  1. **The rulings.**
     - every bare literal parks, whatever its source (recommended
       here), or the pass is told which relations park;
     - every exclusion parks (recommended here), or only one that
       reads a source;
     - at a barrier, forks are discharged narrowest first with an
       unknown width last (recommended here), or in the order parked;
     - where the scratch of a trial loses the parked list: in
       `Trial`, or in the pass through a hook (recommended here).
  2. **The hook, first.** In logic `goals/optimizer` and
     `constraints/` (both stop-and-ask).
     - the failing test is the probe: 2 runs expected under
       `ParkingOptimizer`, 4 observed;
     - `Optimizer` gains a third hook beside `entering` and `leaving`,
       called where a side computation's starting package is made;
       each pass removes its own state; `pipeline` composes it;
     - `Trial` calls it for its scratch, and `Subsolve` calls it next
       to `Propagation.withoutOwed`;
     - check whether an aggregate discharges the outer list before
       `Subsolve` starts, and add its test either way.
  3. **Price `Parking`.** `OrderingOptimizer` treats an unrecognised
     goal as a barrier, and `Parking` is one. A test of
     `pipeline(parking, ordering)` against `pipeline(ordering,
     parking)` over one conjunction, then `Parking` answers 1.
  4. **Park the goal reading.** The pass recognises a bare literal and
     parks it; `Parked` holds it beside the disjunctions. Receipts,
     over a counting source:
     - a literal written before its binder makes one read, and the
       read carries the bound column;
     - a literal written before an FD constraint on one of its
       columns, over SQL: the statement carries the constraint in its
       `WHERE`;
     - a literal whose binder is a disjunction makes one read per
       branch.
  5. **Park the exclusion.** Receipts over a counting source: an
     exclusion written before its binder makes one read; an exclusion
     of a rule literal whose body holds an exclusion gives the answers
     of today.
  6. **The tabling receipt.** The 3-edge ring of November 26 2026
     under the pass, with the base read as a bare literal: `reach(1,
     y)` and `reach(x, y)` give the answers of today.
  7. **The discharge order.** Only after the ruling. Needs a width
     for a parked literal (`AnswerSource.estimate`) and for a parked
     disjunction (its alternatives).
  8. **Try it on an application.** Library, which has the
     exclusions: turn the pass on, compare answers with the suite, and
     count statements with `org.clauseway.pldb.sql` at DEBUG.
  9. **Amend `deferred-lookups.md`.** It is marked superseded on the
     ground that the narrowing store subsumes its win. The second
     measurement above shows that as built it does not.
- **links**: logic notes/conde-parks-until-enforce.md (the parking this
  extends), logic reference/optimizer.md, design/deferred-lookups.md
  (the same win, argued for the bare literal), design/query-planning.md
  §5 (a planner that simulates bindings; this note does not need it).
  Deliberately not in this note: join pushdown, pushing a Support to
  SQL as an `IN` list, a two-phase enforce, and real row estimates for
  `SqlFetch`. Each gets its own note if it is taken up

## The claim

A literal over `leg(from, to)` with both columns free reads the whole
table. Over SQL that can be 50 000 rows on one REST call. The human's
position (November 26 2026): no real program tolerates that. What a
read asks for depends on what is bound when it is made, so the cure is
to make the read as late as it can be made without cost.

The claim:

1. The parking pass collects every goal that reads a source: the goal
   reading of a literal, and an exclusion. It does not run them where
   they are written.
2. When a Barrier is crossed, the pass runs what it collected, in the
   knowledge the whole segment has produced.
3. A side computation starts with nothing collected. What was
   collected outside it stays outside.

Nothing is declared: there is no pattern on the relation, on the
literal or on the question. The goals stay as they are. A literal
applied without the pass reads where it stands, as today.

## Why the barrier

Reading late costs something in two places only:

- **Across a fork.** A read that waits until after a disjunction has
  forked is made once per branch.
- **Across a tabled call.** The bound arguments of a tabled call are
  the key of its table. A read that would have bound an argument, and
  now happens after the call, leaves the call with a wider key: more
  entries, more work, and for some rules no termination. The answers
  are the same.

A Barrier marks both. `ParkingOptimizer` already discharges what it
parked when one is crossed: the answer leaving, a tabled call,
committed choice, an aggregate. So the barrier is the last moment at
which lateness is free, and a collected read is always made before an
answer leaves.

By then every posting and every propagator in the segment has
contributed. An FD constraint or a nogood written after the literal is
in the store, and `SqlFetch` compiles it into the statement.

The pass simulates nothing and looks nothing up. It runs the goal and
the goal reads with what is there.

## Why the goal reading and not the posting reading

A literal has two readings. As a goal it reads and forks where it
stands. As a posting it leaves a record, narrows with other records
through Supports, and forks at grounding.

The late read was first argued for the posted literal. The search of
the applications changed that: no application writes one. The posting
reading is reached only through exclusion.

A bare literal is a fork over its rows, and the parking pass exists to
hold forks back. Parking the goal reading gives the late, narrow read
for what the applications write, with no change to the posted record.

What the posting reading keeps, and the parked goal reading does not
have:

- narrowing between two literals before either forks;
- the fork order chosen at grounding, narrowest first;
- a record that has not read yet, which is where join pushdown would
  attach.

No application uses these today. The event that reopens the posted
literal is a real question that joins two wide relations.

## Exclusion

`exclude` states a nogood. Its contract: the nogood is examined when
it is stated, verified again on every revise, and decided at the
latest at labelling. An exclusion written before its binder is
therefore examined with its columns free, and again each time
something changes.

Collected, it is stated at the barrier. If its columns are bound by
then it is decided on the spot, with one narrow read and no later
verification.

Delaying it is safe. An exclusion only removes answers, and every
place where its absence could be observed is a barrier.

Not known: what an exclusion over a literal with free columns reads
when it is stated. It decides how much the 16 exclusions in the
applications pay today.

## A side computation sets the collected state aside

This is a defect in what exists, found while checking the design.

A trial examines an exclusion in a scratch copy of the package. The
copy keeps every store, the parked list among them. The trial runs
under a Barrier, so the pass discharges the outer list inside the
scratch. The forks are computed and thrown away, and made again when
the real barrier comes. The first measurement above shows it: 4 runs
where 2 are right. No existing test puts `ParkingOptimizer` and an
exclusion together.

With reads collected as well, each trial would also repeat the
collected reads.

There are two kinds of boundary:

- **On the branch's own path**: the answer leaving, a tabled call,
  committed choice. The branch goes through, so what it parked is
  discharged. `entering` and `leaving` do this.
- **Into a side computation**: a trial, a subsolve. What is parked
  belongs to the branch outside. It is set aside: the side computation
  starts empty and the outer list stays.

`Subsolve` already sets aside the branch's parked suspensions, through
`Propagation.withoutOwed`, and says why: "inert inside, they ripen in
the branch that owns them". The optimizer's list needs the same, and
the human's choice (November 27 2026) is to give the optimizer a hook
for it.

Setting aside is safe for a trial. A trial answers entailed, refuted
or owed. With the outer disjunction not yet forked it knows less;
what is refuted or entailed with less knowledge is so in every fork,
and the rest is owed and verified after the real fork. Reasoned, not
tested.

This is also what makes nesting work without the pass looking inside
an exclusion. An exclusion of a rule whose body holds exclusions opens
a trial inside a trial. Each one sets aside on entry and discharges
only what was collected inside it.

## Which goals are collected

The pass is in logic and knows no relation. A marker type cannot
carry the decision either: a literal over SQL and a literal over
memory are one type, and the source is a value supplied at run time
(the human, November 27 2026).

The recommendation is that the decision does not exist: every bare
literal parks.

- The pass parks every disjunction without asking its width, and a
  literal is a fork whatever its source.
- A later read of an in-memory store also has more columns bound.
- The source still matters in the discharge order, which uses
  run-time values.
- No application runs a pass today, so nothing existing changes.

If a case appears where a relation must not park, the pass takes a
list of exceptions.

## The order at the barrier

Everything collected is a fork or a check. At a barrier there may be
parked disjunctions, parked literals and parked exclusions.

Today parked disjunctions fork in the order they were parked.
`OrderingOptimizer` sorts a segment by price before the run, on the
assumption that a goal forks where it stands. Under the parking pass
that assumption fails for every parked goal: its position decides
nothing. The price would be useful at the discharge, where the rule
is narrowest first.

The recommended rule:

- an exclusion whose columns are bound runs first: it cannot fork;
- then the narrowest fork;
- a fork of unknown width goes last. Every SQL literal is one today,
  because `SqlFetch.estimate` answers `Long.MAX_VALUE`. Last is the
  right place for it: it reads with the most columns bound.

## Tabling

The known rule (the human, November 26 2026): in a tabled recursive
rule the base read is eager and the recursive literal may be posted.

`Tabling.produce` runs the body under a Barrier. So a base read that
the pass collected is made behind each emission, before the answer
reaches the table, and the rule holds. A literal ahead of the
recursive call is made on entering the call, before the key is fixed.
Read from the code; obligation 6 runs it.

## What it costs

- **A failure is found later.** A read that would have failed where
  it was written lets the segment's determinate work run first.
- **The hazard `ParkingOptimizer` names grows.** A recursion with no
  disjunction and no barrier, which stops only because a read fails or
  binds, runs forever once the read is parked. The cure is the same: a
  Barrier on the loop.
- **A lookup that returns one row is delayed.** Its binding arrives
  at the barrier and not in the middle of the segment.
- **Without the pass nothing changes.** A question that does not turn
  it on reads as today.

## What was set aside on the way

- **A read pattern as the timing rule** (`ground(from).or(ground(to))`
  declared on the relation, then on the question, then as an argument
  of the pass). With one rule, "collect and discharge at the barrier",
  it has nothing to decide about when a read is made. The pattern
  itself is not dropped: see the next section.
- **A posting that waits** in the store until enough is bound. The
  human found a posting that is injected and then waits a strange
  concept, and a read made when it first becomes possible misses what
  the rest of the segment adds.
- **Placement before the run**, by simulating what is bound. It
  cannot see a variable bound inside a rule.
- **The source decides**, by refusing a wide probe or through
  `estimate`. A source knows nothing of the engine, and an estimate
  may be infinite only because nobody implemented it.

## A separate feature: the read pattern as a guard

The human (November 27 2026): read patterns are still useful as a
different feature, a guard against wide reads. It is not part of this
note's claim and gets its own note when it is taken up. What is
already argued for it:

- **It refuses; it does not schedule.** A pattern states what must be
  known about a relation's columns for a read to be acceptable. A read
  made while it is unmet is refused by relation and pattern.
- **It is question dependent.** A batch job may read `leg` whole and a
  REST handler may not, over the same relation and rules.
- **It is written over columns**, with `ground(column)`, `and`, `or`.
  `Property.ground()` is its one-column case on the relation.
- **The two features meet at the read.** Without the pass the guard
  refuses a literal written before its binder. With the pass the read
  is made at the barrier, when the most is known, so a refusal there
  means the question really asks for the wide read.

The form chosen by the human (November 27 2026): a new pass in pldb,
`PatternGuard`.

- It takes the patterns when it is constructed, per relation.
- It looks for literals of those relations, bare or under an
  exclusion.
- Where it finds one, it takes it out and puts in its place a new
  literal with the pattern in it.
- The literal knows how to read its pattern and guards its own read.

What the code gives for this, read and not run:

- **Bare.** The pass meets the literal itself in `visit(Goal)`.
  `Literal.apply` calls `requireGroundColumns` before it reads; the
  pattern is checked in the same place.
- **Under an exclusion.** The pass meets the exclusion: an activation
  of a `Nogood`, which holds the literal in its posted form, a
  `TablePropagator` or `TableParkingPropagator` with its source,
  relation and arguments. The pass rebuilds that posted form with the
  pattern and states the exclusion over it. The literal's `posted()`
  hands its pattern to the propagator it builds, and the propagator
  checks it where it reads.
- **Nothing in logic changes.** In pldb: the literal kinds and the two
  propagators gain a pattern, and the pass is new.
- A literal applied inside an opaque goal is not reached. This is the
  reach of every pass.

To decide when it is built: whether the pattern is part of a
propagator's equality.

## Prior art

Searched November 26–27 2026:

- **The Basic Andorra Model**: run everything determinate before any
  fork. `ParkingOptimizer` cites it. In the basic model the fork taken
  when nothing determinate is left is the leftmost, not the narrowest.
- **Fail-first** (Haralick and Elliott, 1980): fork where the fewest
  choices are left.
- **Warren, VLDB 1981**: reorder the goals of a Prolog query to
  minimise tuples accessed. The ancestor of `OrderingOptimizer`.
- **Debray and Lin, 1993**: an upper bound on the number of solutions
  of each predicate, combined into a cost.
- **Selinger et al., 1979** and **eddies** (Avnur and Hellerstein,
  2000): a plan fixed from estimates before the run, against routing
  decided during it.
- **Binding patterns** (Florescu, Levy, Manolescu, Suciu, 1999),
  **Mercury modes**, **SICStus `block`**, **BigQuery
  `require_partition_filter`**, **Cassandra `ALLOW FILTERING`**:
  declared patterns. The last two are guards in the sense of the
  section above; Cassandra's is declared on the query.

Not found: a system that parks in the Andorra way and then forks the
narrowest goal by a price. From memory and not searched: that
constraint solvers prefer an order recomputed at each choice to one
fixed beforehand.
