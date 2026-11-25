package com.hiltonroscoe.gufo.harness;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Citation vocabulary at {@code https://hiltonroscoe.com/ns/gufo/citation#}.
 * The document is the sibling checkout {@code gufo-citation/ontology/gufo-citation.ttl},
 * the same layout a gate uses for {@code gufo-markup/ontology/foundational.ttl}.
 * Pass {@link #ontologyFile()} as a {@link com.hiltonroscoe.gufo.harness.gate.SupportOntology}
 * so {@code SimpleIRIMapper} resolves {@code owl:imports} offline.
 * A reasoned spine does not import this ontology.
 */
public final class CitationVocabulary {

    /** Ontology IRI of the citation vocabulary. */
    public static final String NAMESPACE = "https://hiltonroscoe.com/ns/gufo/citation#";

    private static final Path RELATIVE = Path.of("..", "gufo-citation", "ontology", "gufo-citation.ttl");

    private CitationVocabulary() {}

    /**
     * Local Turtle file for {@link #NAMESPACE}.
     * When {@code project.root} is set, the file is that directory's sibling
     * {@code gufo-citation/ontology/gufo-citation.ttl}, the same path a spec
     * gate uses for {@code gufo-markup/ontology/foundational.ttl}.
     * Otherwise the lookup walks up from the working directory.
     */
    public static Path ontologyFile() {
        String rootProp = System.getProperty("project.root");
        if (rootProp != null && !rootProp.isBlank()) {
            Path fromProp = candidate(Path.of(rootProp));
            if (fromProp == null) {
                throw new IllegalStateException(
                        "sibling checkout gufo-citation/ontology/gufo-citation.ttl is not beside project.root");
            }
            return fromProp;
        }
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (int i = 0; i < 6 && dir != null; i++) {
            Path found = candidate(dir);
            if (found != null) {
                return found;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException(
                "sibling checkout gufo-citation/ontology/gufo-citation.ttl is not present");
    }

    private static Path candidate(Path start) {
        Path file = start.toAbsolutePath().resolve(RELATIVE).normalize();
        return Files.isRegularFile(file) ? file : null;
    }
}
