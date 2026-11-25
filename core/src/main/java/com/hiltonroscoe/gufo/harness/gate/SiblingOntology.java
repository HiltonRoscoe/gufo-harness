package com.hiltonroscoe.gufo.harness.gate;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A sibling checkout is the dependency. A missing file fails the test.
 * There is no enable-if on a personal path.
 */
public final class SiblingOntology {

    private SiblingOntology() {}

    public static Path require(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            String shown = path == null ? "null" : path.toAbsolutePath().toString();
            throw new IllegalStateException("sibling ontology is required and was not found: " + shown);
        }
        return path;
    }
}
