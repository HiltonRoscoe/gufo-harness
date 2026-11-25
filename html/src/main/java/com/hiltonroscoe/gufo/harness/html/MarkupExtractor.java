package com.hiltonroscoe.gufo.harness.html;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

/**
 * Writes a plain-text reading copy of an HTML or XML specification.
 * The XML parser is given an empty external DTD so a referenced DTD is not fetched.
 * The caller chooses the input and output paths.
 */
public final class MarkupExtractor {

    private static final Pattern TAG = Pattern.compile("<[^>]+>");
    private static final Pattern COMMENT = Pattern.compile("(?s)<!--.*?-->");

    private MarkupExtractor() {}

    public static String xmlText(Path xml) throws IOException, XMLStreamException {
        var factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, true);
        factory.setXMLResolver((publicID, systemID, baseURI, namespace) -> new StringReader(""));
        var text = new StringBuilder();
        try (var in = Files.newInputStream(xml)) {
            var reader = factory.createXMLStreamReader(in);
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.CHARACTERS || event == XMLStreamConstants.CDATA) {
                    text.append(reader.getText());
                }
            }
            reader.close();
        }
        return text.toString();
    }

    public static String htmlText(Path html) throws IOException {
        var raw = Files.readString(html, StandardCharsets.UTF_8);
        return TAG.matcher(COMMENT.matcher(raw).replaceAll(" ")).replaceAll(" ");
    }

    public static void writeXmlText(Path xml, Path out) throws IOException, XMLStreamException {
        Files.createDirectories(out.getParent() == null ? Path.of(".") : out.getParent());
        Files.writeString(out, xmlText(xml), StandardCharsets.UTF_8);
    }

    public static void writeHtmlText(Path html, Path out) throws IOException {
        Files.createDirectories(out.getParent() == null ? Path.of(".") : out.getParent());
        Files.writeString(out, htmlText(html), StandardCharsets.UTF_8);
    }
}
