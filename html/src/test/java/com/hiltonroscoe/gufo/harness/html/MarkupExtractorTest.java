package com.hiltonroscoe.gufo.harness.html;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarkupExtractorTest {

    @TempDir
    Path dir;

    @Test
    void xmlTextDropsTagsAndDoesNotFetchADtd() throws Exception {
        Path xml = dir.resolve("spec.xml");
        Files.writeString(xml, """
                <?xml version="1.0"?>
                <!DOCTYPE spec SYSTEM "xmlspec.dtd">
                <spec><p>A document has one root.</p><!-- hidden --></spec>
                """);
        String text = MarkupExtractor.xmlText(xml);
        assertTrue(text.contains("A document has one root."));
        assertFalse(text.contains("<p>"));
        assertFalse(text.contains("hidden"));
    }

    @Test
    void htmlTextDropsTagsAndComments() throws Exception {
        Path html = dir.resolve("spec.html");
        Files.writeString(html, "<html><body><p>Namespace names stay URI references.</p><!-- note --></body></html>");
        String text = MarkupExtractor.htmlText(html);
        assertTrue(text.contains("Namespace names stay URI references."));
        assertFalse(text.contains("<p>"));
        assertFalse(text.contains("note"));
    }
}
