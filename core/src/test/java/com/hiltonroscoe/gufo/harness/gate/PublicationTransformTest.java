package com.hiltonroscoe.gufo.harness.gate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PublicationTransformTest {

    @TempDir
    Path dir;

    @Test
    void countAndStripSpecQuotes() throws Exception {
        Path src = dir.resolve("mod.ttl");
        Files.writeString(src, """
                @prefix ex: <http://example.org/spec#> .
                ex:Document ex:specQuote "verbatim" .
                ex:Document ex:clauseNumber "1" .
                """);
        String iri = "http://example.org/spec#specQuote";
        assertEquals(1, PublicationTransform.countSpecQuotes(iri, List.of(src)));
        Path out = dir.resolve("public.ttl");
        assertEquals(1, PublicationTransform.stripSpecQuotes(iri, List.of(src), out));
        assertEquals(0, PublicationTransform.countSpecQuotes(iri, List.of(out)));
        assertEquals(1, PublicationTransform.countSpecQuotes("http://example.org/spec#clauseNumber", List.of(out)));
    }
}
