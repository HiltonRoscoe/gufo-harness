package com.hiltonroscoe.gufo.harness.gate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SiblingOntologyTest {

    @TempDir
    Path dir;

    @Test
    void aMissingSiblingFails() {
        Path missing = dir.resolve("gufo-xml1.0").resolve("ontology").resolve("foundational.ttl");
        var error = assertThrows(IllegalStateException.class, () -> SiblingOntology.require(missing));
        assertTrueMessage(error, missing);
    }

    @Test
    void aPresentSiblingIsTheFile() throws Exception {
        Path file = dir.resolve("foundational.ttl");
        Files.writeString(file, "<https://hiltonroscoe.com/ns/gufo/xml#> a <http://www.w3.org/2002/07/owl#Ontology> .\n");
        assertEquals(file, SiblingOntology.require(file));
    }

    private static void assertTrueMessage(IllegalStateException error, Path missing) {
        if (!error.getMessage().contains(missing.toAbsolutePath().toString())) {
            throw new AssertionError(error.getMessage());
        }
    }
}
