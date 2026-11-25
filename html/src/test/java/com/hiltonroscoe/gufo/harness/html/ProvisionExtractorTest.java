package com.hiltonroscoe.gufo.harness.html;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProvisionExtractorTest {

    private static final String XQUERY_FRAGMENT = """
            <html><body>
            <div id="sec-document">
            <h2>3 Document</h2>
            <p>A processor MUST accept a well-formed document. It MAY reject a fragment.</p>
            <pre>[1] document ::= prolog element</pre>
            <div id="sec-element">
            <h3>3.1 Element</h3>
            <p>The element MUST NOT be empty when the model requires content.</p>
            <pre>[2] element ::= EmptyElemTag</pre>
            </div>
            </div>
            </body></html>
            """;

    @Test
    void theSameHtmlYieldsTheSameProductionsAndRequirements() {
        var first = ProvisionExtractor.extractHtml(XQUERY_FRAGMENT, ProvisionExtractor.Conformance.RFC_2119);
        var second = ProvisionExtractor.extractHtml(XQUERY_FRAGMENT, ProvisionExtractor.Conformance.RFC_2119);
        assertEquals(first, second);
        assertEquals(List.of("sec-document", "sec-element"),
                first.sections().stream().map(ProvisionExtractor.Section::id).toList());
        assertEquals("sec-document", first.sections().get(1).parentId());
        assertEquals(List.of("1", "2"),
                first.productions().stream().map(ProvisionExtractor.Production::id).toList());
        assertEquals(List.of("document", "element"),
                first.productions().stream().map(ProvisionExtractor.Production::name).toList());
        assertEquals(List.of("MUST", "MAY", "MUST NOT"),
                first.provisions().stream().map(ProvisionExtractor.Provision::keyword).toList());
        assertEquals("sec-element", first.provisions().get(2).sectionId());
    }

    @Test
    void isoShallIsARequirementAndMustNotIsNotConfusedWithMust() {
        var manifest = ProvisionExtractor.extractText("""
                4 Conformance
                The parser shall reject an undeclared entity.
                4.1 Recommendations
                A profile should document its differences.
                """, ProvisionExtractor.Conformance.ISO);
        assertEquals(List.of("4", "4.1"),
                manifest.sections().stream().map(ProvisionExtractor.Section::id).toList());
        assertEquals("4", manifest.sections().get(1).parentId());
        assertEquals(List.of("SHALL", "SHOULD"),
                manifest.provisions().stream().map(ProvisionExtractor.Provision::keyword).toList());
        assertEquals("4\tSHALL\tThe parser shall reject an undeclared entity.\n"
                        + "4.1\tSHOULD\tA profile should document its differences.\n",
                ProvisionExtractor.requirementsTable(manifest));
    }
}
