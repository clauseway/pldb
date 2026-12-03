// ABOUTME: Relation declarations: relations, columns, schemas and anonymous rows, and the answer
// ABOUTME: codec. Markers, aggregations and the literals built over them live in the subpackages.

/**
 * How a relation is declared. {@link org.clauseway.pldb.relations.Relation}
 * names a relation and its {@link org.clauseway.pldb.relations.Property} columns;
 * {@link org.clauseway.pldb.relations.RelationN} is its value implementation.
 * {@link org.clauseway.pldb.relations.Schema} is a relation schema as a type, an
 * instance being a row of it, with {@link org.clauseway.pldb.relations.Schema.Anonymous}
 * for a row of no Java type. {@link org.clauseway.pldb.relations.Answers} encodes and
 * decodes {@code Answer<Relation>} rows. What a caller may put in a column besides a
 * variable or a value is in the {@code markers} subpackage, the functions an
 * aggregation marker asks for in {@code aggregations}. A relation applied to a row is
 * a literal, built and read in the {@code literals} subpackage.
 */
package org.clauseway.pldb.relations;
