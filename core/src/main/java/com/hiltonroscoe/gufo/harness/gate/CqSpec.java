package com.hiltonroscoe.gufo.harness.gate;

/**
 * A competency question read from the Turtle catalog or built for a test.
 *
 * @param id            short identifier, such as {@code cq1}
 * @param sparql        a SPARQL SELECT or ASK query, empty for a probe
 * @param expectedCount for an entailment SELECT, the expected row count; for ASK, 1 when true.
 *                      Zero is an open-world negative and does not pass
 * @param form          {@code entailment}, {@code inconsistency}, or {@code disjoint}
 * @param probe         Turtle asserted with the ontology when {@code form} is {@code inconsistency}
 * @param left          one class of an {@code owl:disjointWith} negative
 * @param right         the other class of that negative
 */
public record CqSpec(
        String id,
        String sparql,
        int expectedCount,
        String form,
        String probe,
        String left,
        String right
) {
    public CqSpec {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("competency question id is required");
        }
        if (sparql == null) {
            sparql = "";
        }
        if (form == null || form.isBlank()) {
            form = "entailment";
        }
    }

    /** An entailment question. {@code expectedCount} of zero does not pass. */
    public CqSpec(String id, String sparql, int expectedCount) {
        this(id, sparql, expectedCount, "entailment", null, null, null);
    }

    /** Assert {@code probeTurtle} and expect the reasoner to fail. */
    public static CqSpec inconsistency(String id, String probeTurtle) {
        return new CqSpec(id, "", 0, "inconsistency", probeTurtle, null, null);
    }

    /** The ontology must assert {@code owl:disjointWith} between the two classes. */
    public static CqSpec disjoint(String id, String left, String right) {
        return new CqSpec(id, "", 1, "disjoint", null, left, right);
    }

    /** An ASK or SELECT whose expected answer is false only because nothing was asserted. */
    public boolean openWorldNegative() {
        return "entailment".equals(form) && expectedCount == 0;
    }
}
