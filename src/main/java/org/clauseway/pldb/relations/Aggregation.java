package org.clauseway.pldb.relations;

// ABOUTME: An aggregation: many values of one column made into one value, known by its name
// ABOUTME: and computed in memory by a collector.

import java.util.stream.Collector;

/**
 * What an aggregation marker asks for in the column where it stands.
 * The name is the aggregation's identity: it enters the name of the
 * relation the aggregated call generates, so two aggregations over one
 * column answer from separate tables.
 */
public interface Aggregation<T, R> {

	String name();

	/** The computation over the values of one group; a group is never empty. */
	Collector<T, ?, R> collector();
}
