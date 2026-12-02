# An aggregation is a marker in a column: the call is grouped by the columns left over

- **status**: partly built — a design conversation (November 29 –
  December 2 2026); obligations 1 to 4 and 7 are built on branch
  `aggregating-literal`, the others are not
- **evidence held**:
  - **a reading** of `LiteralBuilder`, `Projection`, `RuleLiteral`,
    `ProjectedExternal`, `Ignored`, `MagicVar`, `GoalProducer`,
    `TableParkingPropagator`, `Codec.arg` and `withCodec`,
    `Literal.option` and `Literal.flag`, of logic's `Aggregate`, and of
    library's `Rules` (`queueHead`, `checkOutDenial`);
  - **the human's statement** (December 1 2026) that a rule's body can
    wait for another relation to be complete: it is a wait on the seal
    of a scope. Not run for an aggregation;
  - **a test that exists** for the same form of wait:
    `UnstratifiedNegationTest` (p :- not p is refused with "blocked at
    unsealed"), and `WeightedRuleLiteralTest` for a minimum folded by
    the cell;
  - **a web search** for prior art (November 29 2026), read as search
    summaries and documentation pages; the papers were not opened.
  - **tests that pass** (`AggregatingTest`, December 2 2026) for
    obligations 1 to 4 and 7, with `min`, `max`, `count` and `sumInt`.
    They also show that a group column with a value reaches the source
    in the probe, and that a call for one group is answered from the
    table of all groups.
  Everything else is derivation. The examples in this note were not
  run as written
- **imports**: ignored(), Literal, RuleLiteral, AnswerSource, Measures,
  seal, outside reader, strand refusal. Adopted by the human (December
  1 2026), to enter the glossary at graduation:
  - **aggregation**: many values of one column made into one value;
  - **aggregation marker**: the magic variable that asks for an
    aggregation in the column where it stands;
  - **group column**: a column of an aggregated call that holds a
    variable or a value;
  - **generated rule**: a rule the builder writes for a call that holds
    markers, and calls in its place;
  - **projecting literal**: the call of a generated rule whose body is
    the full call; what `ignored()` alone gives;
  - **aggregating literal**: the call of a generated rule whose body
    waits for the full relation and aggregates its rows
- **obligations**:
  1. **The basic aggregation.** One marker in a call over a `solving`
     literal and over a `from` literal; `min` first. Receipt: one row per
     group, the result in the marker's variable. This is also the
     first receipt that a generated rule's body waits for the seal of
     the relation it reads, so it is the cheapest disproof of the
     mechanism. The choice between the plain, the projecting and the
     aggregating literal is written once, for every terminal of the
     builder.
  2. **The rows an aggregation reads.** A receipt that two rows which
     differ only in an ignored column are two values for the
     aggregation (two loans with a fee of 5 sum to 10), and that a
     count counts the rows of the group.
  3. **No row for an empty group.** A receipt for every shipped
     aggregation, and a receipt that `Literal.option` or `Literal.flag`
     around the call recovers the zero, with and without a group
     column.
  4. **A row that does not hold whole.** A row that leaves any column
     free or only constrained refuses, and the error names the relation
     and the column. A row that holds only under a condition refuses,
     and the error names the relation.
  5. **Several markers.** Two or more markers in one call aggregate
     over the same groups and give one row per group. Two aggregations
     of the user's own with different names over one column keep
     separate rows, and so do two with the same name from two
     namespaces.
  6. **Optional columns.** `none()` and `some(ignored())` in an
     aggregated call, a receipt each. An aggregation marker inside
     `some` refuses, and the error names the column.
  7. **An aggregation inside its own recursion.** A receipt that a rule
     which aggregates over a relation that depends on that rule meets
     the strand refusal, as p :- not p does, and that the refusal names
     the aggregation that waits.
  8. **A weighted query.** A receipt for what a group's row holds in a
     query that asks for measures; the ruling is that it holds no
     value.
  9. **The consumer.** library's `queueHead` and `checkOutDenial`
     written with markers, library's tests green.
  10. **The removals**, each its own change after obligation 9:
      `Aggregate` leaves logic; the `ground()` column marker leaves
      pldb with the `PatternGuard` change.
  11. **Graduation.** `domain-layer.md` and the README describe the
      marker; the glossary takes the adopted terms.
- **deferred, each with the event that reopens it**:
  - **pushdown** of an aggregated call to its source as one grouped
    statement: reopens on the first real query that fetches a table to
    answer about one group. The source then recognises an aggregation
    by its identity (rule 10) and answers the aggregated call itself,
    or answers plain rows and the collector runs;
  - **a list aggregation** (`findall`): reopens on the first rule that
    needs a list. Its order and its duplicates are not ruled;
  - **an aggregation marker inside `some`**: reopens on the first rule
    that aggregates an optional column. Its meaning is ruled (rule 9);
  - **an answer for a free aggregated column**: a free cell stands for
    every value, so an aggregation with a bound could answer with the
    bound. Reopens on the first aggregation that declares one.
- **links**: `reads-wait-for-the-barrier.md` (the `PatternGuard`
  section); logic `docs/notes/closed-mode-removal.md` obligation 8;
  logic `docs/reference/condition.md` §8.7

## The claim

An aggregation is asked for at the call, in the column it is taken over:

```java
liveReservation(min(minR), isbn, ignored(), ignored())
```

This reads: per `isbn`, the smallest reservation id, in `minR`. The
call is an ordinary literal. Its rows are one per group: the group
columns and the result.

Each column of the call has one of three roles:

- a column that holds a variable or a value is a **group column**;
- a column that holds an aggregation marker is aggregated, and the
  result is unified with the variable inside the marker;
- a column that holds `ignored()` is neither grouped nor in the result.

## The rules

1. **The aggregation reads the rows of the full relation.** The
   aggregation comes before the projection: an ignored column keeps
   two rows apart for the aggregation, and only then is it gone. The
   rows of a relation are a set, and what keeps two loans apart is the
   loan's id, a column of the relation.
   `loan(ignored(), memberId, sumInt(total))` is the total fee per
   member.
2. **An empty group gives no row**, for every aggregation. A sum or a
   count of nothing is not zero here. The zero is recovered by the
   relation that knows the group exists, through `Literal.option` or
   `Literal.flag` around the call. A call with no group column is one
   group over the whole relation, and over an empty relation it gives
   no row. An aggregation whose result is `ignored()` is an ignored
   column: nobody reads the result, so the call asks only whether the
   group has a row. `Literal.option` writes this form in its second
   branch, and `Literal.flag` needs it from the caller.
3. **A group is never empty**, which follows from rule 2. So a
   minimum, a maximum and a pairwise reduction need no zero and no
   `Optional`.
4. **An aggregation needs rows that hold whole.** A row with a column
   that has no value refuses, whatever the column's role, and so does
   a row that holds only under a condition. A free group column would
   put the row in every group, also in groups that have no other row,
   and those cannot be listed. A free ignored column cannot keep two
   rows apart. A free aggregated column stands for every value: an
   aggregation with a bound could answer with the bound, a count or a
   sum could not, and this build refuses for all. A row under a
   condition is neither in its group nor out of it; the result would
   be one value per case of the condition.
5. **Several markers** aggregate their own columns over the same groups.
   They are independent: a minimum in one column and a maximum in
   another are not taken from the same row.
6. **An aggregation over a join** is an aggregation over a named
   rule: define the join with `.solving(...)` and call it with a
   marker.
7. **An aggregation reads a finished relation.** A rule that aggregates
   over a relation which depends on that rule waits on its own seal.
   That is
   the wait of p :- not p, and the strand refusal already answers it.
   A value aggregated inside a recursion is the work of Measures.
8. **A group's row holds no value** in a weighted query: it is a fact
   about a set of answers.
9. **Optional columns.** `none()` is a value, so its column is a group
   column with a value. `some(ignored())` keeps only the rows that hold
   a value and is not a group column. An aggregation marker inside
   `some` aggregates the values inside and skips the rows with none,
   as SQL's `MAX(col)` skips NULL; `some(count(n))` is SQL's
   `COUNT(col)` and `count(n)` its `COUNT(*)`. This last form is ruled
   and not built in this build.
10. **An aggregation is identified by its namespace and its name.**
    Two collectors cannot be compared, so the name stands for the
    function, and a bare name is not unique: two classes that each
    define "total" over one column would share one table, and one
    would read the other's results. The shipped aggregations live in
    the library's namespace, so `min` means one function everywhere,
    which is what a source needs to answer it with its own `MIN`. A
    source may bring an aggregation of its own in its namespace, with
    a collector for the sources that do not know it. The identity
    reaches the generated relation through the result's column: a
    column has a namespace, as a relation has, and the result's column
    takes the aggregation's. The relation's printed name stays short,
    `loan[member,total(fee)]`, and two relations that print alike are
    still two.

## The face

- `Aggregation<T, R>`: our interface. In this build it gives the Java
  `Collector` that computes in memory, and nothing more.
- `Aggregations`: the aggregations a source can later recognise:
  `min()`, `max()`, `count()`, `sumInt()`, `sumLong()`, `sumDouble()`,
  `mean()`, and `of(namespace, name, collector)` for an aggregation of
  the user's own, over any type a column holds. `min` and `max` ask
  for a `Comparable`; a comparator or a pairwise function goes through
  `of`. The namespace and the name are the aggregation's identity
  (rule 10).
- `aggregating(aggregation, variable)`: the one marker. It has the
  type of the column and holds a variable of the aggregation's result
  type.
- `min(x)`, `max(x)`, `count(x)`, `sumInt(x)` and the others: named
  markers, each one line over `aggregating`.

There is no builder terminal and no lambda. The literal form of an
aggregate is a rule whose body is a marked call.

## The mechanism

A call that holds markers is a call of a generated rule. `ignored()`
does this today:

```
person(name, ignored())

personNames(name) :- person(name, age).     // generated, named person[name]
```

An aggregation marker does the same with a different body:

```
loan(ignored(), m, sumInt(total))

feePerMember(m, total) :- total is the sum of fee over every row loan(id, m, fee).
```

- **The builder chooses once per call**, among three outcomes: no
  marker gives the plain literal; `ignored()` alone gives the
  projecting literal, as today; any aggregation marker gives the
  aggregating literal. The code behind `ignored()` does not change,
  except that the choice moves to one place.
- **The aggregating literal handles `ignored()` itself.** In an
  aggregated call an ignored column is a column that is not a group
  column. The head of the generated rule is the group columns and the
  results, so nothing is left to project.
- **The two generated rules stay two.** A projection is an aggregation
  with nothing aggregated, but its rows pass on as they arrive, which
  a rule inside a recursion needs. An aggregation must wait, because
  one more row changes its result.
- **The body of the aggregating literal** runs the full literal as the
  goal it is, in a search of its own, and waits until that search is
  exhausted (logic's `Exhaustion.collected`, under the aggregation's
  name). It then drops a row that came twice, groups the rows by the
  group columns, runs each marker's collector, and unifies the
  results. The grouping and collecting is a plain function over rows.
- **No `Barrier` and no `Watermark`.** logic's `Aggregate` needed them
  so that a variable bound later could not change a result already
  given. Here every group is in the result, so a later binding of a
  group column picks a row and changes none.
- **A group column that holds a value** passes into the read of the
  full relation, so only that group's rows are read.
- **The aggregating literal holds the full literal as such**, with its
  source, relation and columns, and the role of each column as plain
  data. It never holds a closed goal. Two later features read these
  fields: the pattern guard, which checks a call against a template
  literal of the declared relation and must find that relation inside
  a generated literal; and pushdown, which hands the source the
  relation and the roles. A guard that wrapped the full literal in
  another literal would hide the source from pushdown; the guard
  planned in `reads-wait-for-the-barrier.md` sets a pattern on a
  literal of the same kind and does not wrap.

An aggregation marker is claimed by the first head it appears in, as
`ignored()` is. A marker no literal claims refuses, by the rule every
magic variable follows.

## What it buys and what it does not

Promised, none held:

- aggregations over any type, where logic's `Aggregate` has `sum`,
  `min` and `max` over `Integer` only;
- no mode restriction written into the rule, and no `Barrier` or
  `Watermark` to place by hand;
- a shape that a source can push down: a marker on a literal that
  reads one table is one grouped statement.

Not bought: an aggregation inside a recursion (rule 7), the row that
holds the minimum (rule 5: a second read finds it), and pushdown in
this build. Until pushdown is built, an aggregation over a stored
relation fetches the rows of every group it is asked about.

## The attempt to kill it

- **The COUNT bug** (Kim 1982; Ganski and Wong 1987): a count per group
  loses the groups with nothing in them. Rule 2 accepts this and names
  the fix the literature names, an outer join.
- **Aggregation through recursion**: rule 7. The cheapest disproof of
  the note is a recursive aggregation that neither refuses nor answers
  right. Obligation 7 is that test.
- **Set against bag**: SQL sums over rows that may repeat; a table
  keeps each answer once. Rule 1 puts the identity in the relation.
  The disproof is a relation whose rows have no identity and whose
  values must still be counted twice; such a relation needs a key
  column first.
- **Order in the source**: Java and a database may order strings
  differently. This does not touch the in-memory build. It becomes the
  source's answer to "can you run this aggregation over this column".

## Prior art

Looked up November 29 2026 through search summaries and documentation.

- A relation per group: SQL `GROUP BY`; Prolog `aggregate/3` over
  `bagof`, which fails on an empty group; Soufflé, which groups by the
  variables bound outside the aggregate.
- A scalar that always answers: Prolog `aggregate_all/3`, where a sum
  of nothing is 0 and a minimum of nothing fails.
- Aggregation inside recursion: XSB's answer subsumption, and Zaniolo
  and others (2017). This is what Measures do. Vandenbroucke's
  soundness caveat was not checked against our measures.
- A hunch, not looked up: query engines such as Calcite and Spark
  describe an aggregate as one object that computes in memory and is
  matched by a backend for pushdown. `Aggregation` has that shape.
