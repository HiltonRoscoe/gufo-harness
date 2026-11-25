package com.hiltonroscoe.gufo.harness.gate;

/**
 * A competency question.
 *
 * @param id            short identifier, such as {@code cq1}
 * @param sparql        a SPARQL SELECT or ASK query
 * @param expectedCount for SELECT, the expected row count; for ASK, 1 when true and 0 when false
 */
public record CqSpec(String id, String sparql, int expectedCount) {}
