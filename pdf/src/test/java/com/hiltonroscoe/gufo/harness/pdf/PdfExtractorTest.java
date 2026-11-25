package com.hiltonroscoe.gufo.harness.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfExtractorTest {

    @TempDir
    Path dir;

    @Test
    void extractsATextLayer() throws Exception {
        Path pdf = dir.resolve("spec.pdf");
        try (var doc = new PDDocument()) {
            var page = new PDPage();
            doc.addPage(page);
            try (var stream = new PDPageContentStream(doc, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(50, 700);
                stream.showText("Specification text long enough to count as a text layer for the extractor.");
                stream.endText();
            }
            doc.save(pdf.toFile());
        }
        var result = new PdfExtractor().extract(pdf);
        assertEquals(1, result.pageCount());
        assertTrue(result.hasTextLayer());
        assertTrue(result.text().contains("Specification text"));
    }
}
