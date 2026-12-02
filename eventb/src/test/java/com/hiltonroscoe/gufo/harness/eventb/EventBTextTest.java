package com.hiltonroscoe.gufo.harness.eventb;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventBTextTest {

    @TempDir
    Path dir;

    @Test
    void fragmentParsesTheSharedOperators() {
        EventBText.parsePredicate("S \u2286 T");
        EventBText.parsePredicate("S \u2229 T = S");
        EventBText.parsePredicate("f(a \u21a6 b) = c");
        EventBText.parseAssignment("phase \u2254 normal");
    }

    @Test
    void checkUsesTheCallerPrefix() throws Exception {
        Path source = dir.resolve("source");
        Files.createDirectories(source);
        Files.writeString(source.resolve("Mini.camille"), """
                context Mini

                sets
                  Phase

                constants
                  normal
                  stopped

                axioms
                  @phases partition(Phase,{normal},{stopped})

                end
                """);
        Path project = CamilleProject.generate(source);
        String registry = """
                demo:EventB-phases a ebcov:EventBCoverage ;
                    ebcov:status "context" ;
                    ebcov:rodinComponent "Mini.buc" ;
                    ebcov:rodinElement "phases" .

                other:EventB-skip a ebcov:EventBCoverage ;
                    ebcov:status "context" ;
                    ebcov:rodinComponent "Missing.buc" ;
                    ebcov:rodinElement "nope" .
                """;

        Set<String> ids = EventBText.check(project, registry, "demo:EventB-");

        assertEquals(Set.of("demo:EventB-phases"), ids);
        assertThrows(IllegalArgumentException.class, () -> EventBText.check(project, registry, " "));
        assertTrue(Files.exists(project.resolve("Mini.buc")));
    }
}
