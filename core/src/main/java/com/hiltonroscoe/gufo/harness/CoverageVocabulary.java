package com.hiltonroscoe.gufo.harness;

import java.io.InputStream;

/**
 * Leaf-clause manifest and coverage-registry vocabulary from
 * {@code com.hiltonroscoe.gufo:gufo-coverage}. The terms live at
 * {@code https://hiltonroscoe.com/ns/gufo/coverage#}. A reasoned specification module
 * declares {@code clauseNumber} at that IRI and does not import the vocabulary.
 */
public final class CoverageVocabulary {

    /** Ontology IRI and term namespace of {@code com.hiltonroscoe.gufo:gufo-coverage}. */
    public static final String NAMESPACE = "https://hiltonroscoe.com/ns/gufo/coverage#";

    /** Classpath location of the vocabulary inside the gufo-coverage jar. */
    public static final String RESOURCE = "/com/hiltonroscoe/gufo/coverage/gufo-coverage.ttl";

    private CoverageVocabulary() {}

    /** IRI of a manifest or registry term, such as {@code Clause} or {@code status}. */
    public static String term(String localName) {
        if (localName == null || localName.isBlank()) {
            throw new IllegalArgumentException("coverage local name is required");
        }
        return NAMESPACE + localName;
    }

    /**
     * The vocabulary document. The stream is the file packaged by
     * {@code com.hiltonroscoe.gufo:gufo-coverage}.
     */
    public static InputStream open() {
        InputStream in = CoverageVocabulary.class.getResourceAsStream(RESOURCE);
        if (in == null) {
            throw new IllegalStateException("com.hiltonroscoe.gufo:gufo-coverage is not on the classpath: " + RESOURCE);
        }
        return in;
    }
}
