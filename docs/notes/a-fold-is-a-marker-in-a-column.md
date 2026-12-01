# A fold is a marker in a column: the call is grouped by the columns left over

- **status**: argued — a design conversation (November 29–30 2026),
  nothing built
- **evidence held**:
  - **a reading** of `LiteralBuilder`, `Projection`, `RuleLiteral`,
    `ProjectedExternal`, `Ignored`, `MagicVar`, `GoalProducer`,
    `Literal.option` and `Literal.flag`, of logic's `Aggregate`, and of
    library's `Rules` (`queueHead`, `checkOutDenial`);
  - **a test that exists** for the same form of wait:
    `UnstratifiedNegationTest` (p :- not p is refused with "blocked at
    unsealed"), and `WeightedRuleLiteralTest` for a minimum folded by
    the cell;
  - **a web search** for prior art (November 29 2026), read as search
    summaries and documentation pages; the papers were not opened.
  Everything else is derivation. No example in this note was run
- **imports**: ignored(), Literal, RuleLiteral, AnswerSource, Measures,
  seal, outside reader, strand refusal. Proposed here and waiting for
  adoption: **fold** (many values of one column made into one value),
  **fold marker** (the magic variable that asks for a fold in the
  column where it stands), **group column** (a column of a folded call
  that holds a variable or a value)
- **obligations**:
  1. **The basic fold.** One marker in a call over a `solving` literal
     and over a `from` literal; `min` first. Receipt: one row per
     group, the result in the marker's variable.
  2. **The rows a fold reads.** A receipt that two rows which differ
     only in an ignored column are two values for the fold (two loans
     with a fee of 5 sum to 10), and that a count counts the rows of
     the group.
  3. **No row for an empty group.** A receipt for every shipped fold,
     and a receipt that `Literal.option` or `Literal.flag` around the
     call recovers the zero, with and without a group column.
  4. **A value that is not ground.** A row that leaves the folded
     column free or only constrained refuses, and the error names the
     relation and the column.
  5. **Several markers.** Two or more markers in one call fold over the
     same groups and give one row per group.
  6. **A fold inside its own recursion.** A receipt that a rule which
     folds over a relation that depends on that rule meets the strand
     refusal, as p :- not p does. No new check is planned.
  7. **A weighted query.** A receipt for what a group's row holds in a
     query that asks for measures; the ruling is that it holds no
     value.
  8. **The consumer.** library's `queueHead` and `checkOutDenial`
     written with markers, library's tests green.
  9. **The removals**, each its own change after obligation 8:
     `Aggregate` leaves logic; the `ground()` column marker leaves pldb
     with the `PatternGuard` change.
  10. **Graduation.** `domain-layer.md` and the README describe the
      marker; the glossary takes the adopted terms.
- **deferred, each with the event that reopens it**:
  - **pushdown** of a folded call to its source as one grouped
    statement: reopens on the first real query that fetches a table to
    answer about one group. `Fold` gains the side a source reads then;
  - **a list fold** (`findall`): reopens on the first rule that needs a
    list. Its order and its duplicates are not ruled.
- **links**: `reads-wait-for-the-barrier.md` (the `PatternGuard`
  section); logic `docs/notes/closed-mode-removal.md` obligation 8;
  logic `docs/reference/condition.md` §8.7

## The claim

An aggregate is asked for at the call, in the column it folds:

```java
liveReservation(min(minR), isbn, ignored(), ignored())
```

This reads: per `isbn`, the smallest reservation id, in `minR`. The
call is an ordinary literal. Its rows are one per group: the group
columns and the result.

Each column of the call has one of three roles:

- a column that holds a variable or a value is a **group column**;
- a column that holds a fold marker is folded, and the result is
  unified with the variable inside the marker;
- a column that holds `ignored()` is neither grouped nor in the result.

## The rules

1. **The fold reads the rows of the full relation.** The fold comes
   before the projection: an ignored column keeps two rows apart for
   the fold, and only then is it gone. The rows of a relation are a
   set, and what keeps two loans apart is the loan's id, a column of
   the relation. `loan(ignored(), memberId, sumInt(total))` is the
   total fee per member.
2. **An empty group gives no row**, for every fold. A sum or a count
   of nothing is not zero here. The zero is recovered by the relation
   that knows the group exists, through `Literal.option` or
   `Literal.flag` around the call. A call with no group column is one
   group over the whole relation, and over an empty relation it gives
   no row.
3. **A group is never empty**, which follows from rule 2. So a
   minimum, a maximum and a pairwise reduction need no zero and no
   `Optional`.
4. **A fold needs values.** A row whose folded column is not ground
   refuses.
5. **Several markers** fold their own columns over the same groups.
   They are independent: a minimum in one column and a maximum in
   another are not taken from the same row.
6. **A fold over a join** is a fold over a named rule: define the join
   with `.solving(...)` and call it with a marker.
7. **A fold reads a finished relation.** A rule that folds over a
   relation which depends on that rule waits on its own seal. That is
   the wait of p :- not p, and the strand refusal already answers it.
   A value folded inside a recursion is the work of Measures.
8. **A group's row holds no value** in a weighted query: it is a fact
   about a set of answers.

## The face

- `Fold<T, R>`: our interface. In this build it gives the Java
  `Collector` that computes in memory, and nothing more.
- `Folds`: the fold values a source can later recognise: `min()`,
  `max()`, `count()`, `sumInt()`, `sumLong()`, `sumDouble()`, `mean()`,
  and `of(collector)` for a fold of the user's own, over any type a
  column holds. `min` and `max` ask for a `Comparable`; a comparator or
  a pairwise function goes through `of`.
- `folding(fold, variable)`: the one marker. It has the type of the
  column and holds a variable of the fold's result type.
- `min(x)`, `max(x)`, `count(x)`, `sumInt(x)` and the others: named
  markers, each one line over `folding`.

There is no builder terminal and no lambda. The literal form of an
aggregate is a rule whose body is a marked call.

## The mechanism, as planned

`ignored()` already makes the builder produce two literals: the full
one, and a generated rule whose head lacks the ignored column and whose
body is the full literal. A fold marker takes the same path. The
generated literal has the group columns and the result as its head. To
answer, it reads the full literal's rows as an outside reader at the
seal, groups them, and runs each marker's collector over its column.

The marker is claimed by the first head it appears in, as `ignored()`
is. A marker no literal claims refuses, by the rule every magic
variable follows.

## What it buys and what it does not

Promised, none held:

- folds over any type, where logic's `Aggregate` has `sum`, `min` and
  `max` over `Integer` only;
- no mode restriction written into the rule, and no `Barrier` or
  `Watermark` to place by hand;
- a shape that a source can push down: a marker on a literal that reads
  one table is one grouped statement.

Not bought: a fold inside a recursion (rule 7), the row that holds the
minimum (rule 5: a second read finds it), and pushdown in this build.
Until pushdown is built, a fold over a stored relation fetches the rows
of every group it is asked about.

## The attempt to kill it

- **The COUNT bug** (Kim 1982; Ganski and Wong 1987): a count per group
  loses the groups with nothing in them. Rule 2 accepts this and names
  the fix the literature names, an outer join.
- **Aggregation through recursion**: rule 7. The cheapest disproof of
  the note is a recursive fold that neither refuses nor answers right.
  Obligation 6 is that test.
- **Set against bag**: SQL sums over rows that may repeat; a table
  keeps each answer once. Rule 1 puts the identity in the relation.
  The disproof is a relation whose rows have no identity and whose
  values must still be counted twice; such a relation needs a key
  column first.
- **Order in the source**: Java and a database may order strings
  differently. This does not touch the in-memory build. It becomes the
  source's answer to "can you run this fold over this column".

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
  matched by a backend for pushdown. `Fold` has that shape.
