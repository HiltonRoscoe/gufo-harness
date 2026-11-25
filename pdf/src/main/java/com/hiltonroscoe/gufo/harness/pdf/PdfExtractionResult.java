package com.hiltonroscoe.gufo.harness.pdf;

/**
 * Text extracted from one PDF.
 *
 * @param pageCount    page count
 * @param text         extracted text
 * @param hasTextLayer false when the page average is too small for a text layer
 */
public record PdfExtractionResult(int pageCount, String text, boolean hasTextLayer) {
    public double averageCharsPerPage() {
        return pageCount == 0 ? 0 : (double) text.length() / pageCount;
    }
}
