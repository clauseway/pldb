package org.clauseway.pldb.relations.aggregations;

// ABOUTME: An aggregation: many values of one column made into one value, known by its namespace
// ABOUTME: and name, and computed in memory by a collector.

import java.util.stream.Collector;

/**
 * What an aggregation marker asks for in the column where it stands.
 * The namespace and the name are the aggregation's identity: two
 * collectors cannot be compared, so the name stands for the function,
 * and the namespace keeps two authors' names apart. Both enter the
 * result column of the relation the aggregated call generates, so two
 * aggregations over one column answer from separate tables.
 */
public interface Aggregation<T, R> {

	String namespace();

	String name();

	/** The computation over the values of one group; a group is never empty. */
	Collector<T, ?, R> collector();
}
