package com.hiltonroscoe.gufo.harness.gate;

import com.hiltonroscoe.gufo.harness.Bundled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReferenceAuditTest {

    private static final String SPEC = "https://example.org/spec#";

    @TempDir
    Path dir;

    @Test
    void importingXdmWithoutAnOwnerFailsTheGate() throws Exception {
        Path ontology = write("spec.ttl", """
                @prefix fix: <https://hiltonroscoe.com/ns/gufo/harness-fixture#> .
                @prefix gufo: <http://purl.org/nemo/gufo#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                @prefix rdfs: <http://www.w3.org/2000/01/rdf-schema#> .

                <https://hiltonroscoe.com/ns/gufo/harness-fixture#> a owl:Ontology ;
                    owl:imports <http://purl.org/nemo/gufo#> ;
                    owl:imports <https://hiltonroscoe.com/ns/gufo/xdm#> .

                fix:Document a owl:Class , gufo:Kind ;
                    rdfs:subClassOf gufo:FunctionalComplex ;
                    rdfs:label "document" ;
                    rdfs:comment "A document is a functional complex." .
                """);
        var result = Gate.withGufo(
                "https://hiltonroscoe.com/ns/gufo/harness-fixture#",
                List.of(ontology),
                Bundled.gufoOntology(),
                List.of(Bundled.gufoShapes()),
                List.of(),
                null).run();
        assertTrue(result.profile().passed(), result.report());
        assertTrue(result.useRules().passed(), result.report());
        assertFalse(result.passed(), result.report());
        assertTrue(result.reference().violations().contains(
                "[owner] imports https://hiltonroscoe.com/ns/gufo/xdm# but that owner does not declare a class"),
                result.report());
    }

    @Test
    void importingGrovePassesWhenTheOwnerDeclaresAClass() throws Exception {
        Path grove = write("grove.ttl", """
                @prefix grove: <https://hiltonroscoe.com/ns/gufo/grove#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                <https://hiltonroscoe.com/ns/gufo/grove#> a owl:Ontology .
                grove:Node a owl:Class .
                """);
        Path spec = write("spec.ttl", """
                @prefix ex: <https://example.org/spec#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                <https://example.org/spec#> a owl:Ontology ;
                    owl:imports <https://hiltonroscoe.com/ns/gufo/grove#> .
                ex:Document a owl:Class .
                """);
        var violations = ReferenceAudit.check(SPEC, List.of(spec),
                List.of(new SupportOntology(ReferenceAudit.GROVE, grove)));
        assertTrue(violations.isEmpty(), violations.toString());
    }

    @Test
    void aCommentThatSaysTheOwnerIsMissingCannotAlsoImportIt() throws Exception {
        Path grove = write("grove.ttl", """
                @prefix grove: <https://hiltonroscoe.com/ns/gufo/grove#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                grove:Node a owl:Class .
                """);
        Path spec = write("spec.ttl", """
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                # The grove ontology does not exist yet.
                <https://example.org/spec#> a owl:Ontology ;
                    owl:imports <https://hiltonroscoe.com/ns/gufo/grove#> .
                """);
        var violations = ReferenceAudit.check(SPEC, List.of(spec),
                List.of(new SupportOntology(ReferenceAudit.GROVE, grove)));
        assertTrue(violations.contains(
                "[owner] imports https://hiltonroscoe.com/ns/gufo/grove# and the module says the owner does not exist yet"),
                violations.toString());
    }

    @Test
    void declaringAnOwnerClassInTheSpecFails() throws Exception {
        Path spec = write("spec.ttl", """
                @prefix xdm: <https://hiltonroscoe.com/ns/gufo/xdm#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                <https://example.org/spec#> a owl:Ontology .
                xdm:Node a owl:Class .
                """);
        var violations = ReferenceAudit.check(SPEC, List.of(spec), List.of());
        assertTrue(violations.contains(
                "[owner] declares https://hiltonroscoe.com/ns/gufo/xdm#Node in the specification namespace"),
                violations.toString());
    }

    @Test
    void anIndividualOfAMissingOwnerFails() throws Exception {
        Path spec = write("spec.ttl", """
                @prefix ex: <https://example.org/spec#> .
                @prefix xdm: <https://hiltonroscoe.com/ns/gufo/xdm#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                <https://example.org/spec#> a owl:Ontology .
                ex:sample a xdm:Node .
                """);
        var violations = ReferenceAudit.check(SPEC, List.of(spec), List.of());
        assertTrue(violations.contains(
                "[owner] asserts an individual of https://hiltonroscoe.com/ns/gufo/xdm#Node while that owner is missing"),
                violations.toString());
    }

    @Test
    void aLocalAlignsWithDeclarationFails() throws Exception {
        Path spec = write("spec.ttl", """
                @prefix ex: <https://example.org/spec#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                <https://example.org/spec#> a owl:Ontology .
                ex:alignsWith a owl:ObjectProperty .
                """);
        var violations = ReferenceAudit.check(SPEC, List.of(spec), List.of());
        assertTrue(violations.get(0).startsWith("[alignsWith] declares https://example.org/spec#alignsWith"),
                violations.toString());
    }

    @Test
    void usingTheMarkupPropertyWithoutDeclaringItPasses() throws Exception {
        Path spec = write("spec.ttl", """
                @prefix ex: <https://example.org/spec#> .
                @prefix markup: <https://hiltonroscoe.com/ns/gufo/markup#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                <https://example.org/spec#> a owl:Ontology .
                ex:Query markup:alignsWith ex:Element .
                """);
        var violations = ReferenceAudit.check(SPEC, List.of(spec), List.of());
        assertTrue(violations.isEmpty(), violations.toString());
    }

    @Test
    void aDifferentCitedEditionIsNotAnImport() throws Exception {
        Path imported = write("imported.ttl", """
                @prefix cit: <https://hiltonroscoe.com/ns/gufo/citation#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                <https://example.org/spec#> a owl:Ontology ;
                    owl:imports <https://hiltonroscoe.com/ns/gufo/xml#> .
                <https://example.org/spec#xmlRec> cit:citedEdition "XML 1.0, 10 February 1998" ;
                    cit:modeledBy <https://hiltonroscoe.com/ns/gufo/xml#> .
                <https://hiltonroscoe.com/ns/gufo/xml#> cit:modeledEdition "XML 1.0 Fifth Edition, 26 November 2008" .
                """);
        var violations = ReferenceAudit.check(SPEC, List.of(imported), List.of());
        assertTrue(violations.contains(
                "[edition] imports https://hiltonroscoe.com/ns/gufo/xml# but cited edition "
                        + "\"XML 1.0, 10 February 1998\" is not modeled edition "
                        + "\"XML 1.0 Fifth Edition, 26 November 2008\""),
                violations.toString());

        Path cited = write("cited.ttl", """
                @prefix cit: <https://hiltonroscoe.com/ns/gufo/citation#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                <https://example.org/spec#> a owl:Ontology .
                <https://example.org/spec#xmlRec> cit:citedEdition "XML 1.0, 10 February 1998" ;
                    cit:modeledBy <https://hiltonroscoe.com/ns/gufo/xml#> .
                <https://hiltonroscoe.com/ns/gufo/xml#> cit:modeledEdition "XML 1.0 Fifth Edition, 26 November 2008" .
                """);
        var recorded = ReferenceAudit.check(SPEC, List.of(cited), List.of());
        assertTrue(recorded.isEmpty(), recorded.toString());
    }

    private Path write(String name, String turtle) throws Exception {
        Path file = dir.resolve(name);
        Files.writeString(file, turtle);
        return file;
    }
}
