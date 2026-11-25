package com.hiltonroscoe.gufo.harness.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Extracts text from a specification PDF. A scanned PDF has no usable text layer.
 * This class does not know which standard the PDF is.
 */
public final class PdfExtractor {

    private static final double MIN_CHARS_PER_PAGE = 10.0;

    public PdfExtractionResult extract(Path pdfFile) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdfFile.toFile())) {
            int pageCount = doc.getNumberOfPages();
            String text = new PDFTextStripper().getText(doc);
            boolean hasTextLayer = pageCount == 0
                    || (double) text.length() / pageCount > MIN_CHARS_PER_PAGE;
            return new PdfExtractionResult(pageCount, text, hasTextLayer);
        }
    }
}
