// ABOUTME: Marker variables: what a caller may put in a column in place of a variable or a value,
// ABOUTME: to ignore the column or to aggregate it, and the owner a marker belongs to.

/**
 * A {@link org.clauseway.pldb.relations.markers.MagicVar} is a variable
 * that carries something for the one consumer that recognises it, its
 * {@link org.clauseway.pldb.relations.markers.Owner}.
 * {@link org.clauseway.pldb.relations.markers.Ignored} marks a column
 * projected away at the call site, and
 * {@link org.clauseway.pldb.relations.markers.Aggregating} a column
 * aggregated there. The builder in the {@code literals} subpackage reads
 * them.
 */
package org.clauseway.pldb.relations.markers;
