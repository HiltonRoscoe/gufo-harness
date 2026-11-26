package com.hiltonroscoe.gufo.harness.gate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompetencyCatalogTest {

    private static final String NS = "https://example.org/neg#";

    @TempDir
    Path dir;

    @Test
    void theCatalogIsTheQuestionList() throws Exception {
        Path catalog = dir.resolve("cq.ttl");
        Files.writeString(catalog, """
                @prefix cq: <https://hiltonroscoe.com/ns/gufo/cq#> .
                @prefix ex: <https://example.org/neg#> .

                <https://example.org/neg#open> a cq:Question ;
                    cq:id "open-world" ;
                    cq:polarity "negative" ;
                    cq:form "entailment" ;
                    cq:sparql "ASK { ?x a <https://example.org/neg#Both> }" ;
                    cq:expectedCount 0 .

                <https://example.org/neg#split> a cq:Question ;
                    cq:id "disjoint-kinds" ;
                    cq:polarity "negative" ;
                    cq:form "disjoint" ;
                    cq:left ex:A ;
                    cq:right ex:B .

                <https://example.org/neg#both> a cq:Question ;
                    cq:id "both-kinds" ;
                    cq:polarity "negative" ;
                    cq:form "inconsistency" ;
                    cq:probe \"""@prefix ex: <https://example.org/neg#> . ex:sample a ex:A, ex:B .\""" .
                """);
        var questions = CqCatalog.read(catalog);
        assertEquals(List.of("both-kinds", "disjoint-kinds", "open-world"),
                questions.stream().map(CqSpec::id).toList());
        assertTrue(questions.get(2).openWorldNegative());
        assertEquals("disjoint", questions.get(1).form());
        assertEquals("inconsistency", questions.get(0).form());
    }

    @Test
    void anOpenWorldNegativeFailsEvenWhenTheAskIsFalse() throws Exception {
        var result = run(List.of(new CqSpec("absent", """
                PREFIX ex: <https://example.org/neg#>
                ASK { ?x a ex:Both }
                """, 0)), false);
        var question = result.competencyQuestions().get(0);
        assertFalse(question.passed(), result.report());
        assertTrue(question.toString().contains("open-world negative does not count"), question.toString());
    }

    @Test
    void deletingTheDisjointAxiomFailsTheNegative() throws Exception {
        var present = run(List.of(CqSpec.disjoint("split", NS + "A", NS + "B")), true);
        assertTrue(present.competencyQuestions().get(0).passed(), present.report());

        var deleted = run(List.of(CqSpec.disjoint("split", NS + "A", NS + "B")), false);
        assertFalse(deleted.competencyQuestions().get(0).passed(), deleted.report());
    }

    @Test
    void theForbiddenIndividualMakesTheOntologyInconsistent() throws Exception {
        var probe = CqSpec.inconsistency("both", """
                @prefix ex: <https://example.org/neg#> .
                ex:sample a ex:A, ex:B .
                """);
        var held = run(List.of(probe), true);
        assertTrue(held.competencyQuestions().get(0).passed(), held.report());

        var dropped = run(List.of(probe), false);
        assertFalse(dropped.competencyQuestions().get(0).passed(), dropped.report());
    }

    private GateResult run(List<CqSpec> questions, boolean disjoint) throws Exception {
        String axiom = disjoint ? "; owl:disjointWith ex:B" : "";
        Path ontology = dir.resolve(disjoint ? "with-disjoint.ttl" : "without-disjoint.ttl");
        Files.writeString(ontology, """
                @prefix ex: <https://example.org/neg#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                <https://example.org/neg#> a owl:Ontology .
                ex:A a owl:Class%s .
                ex:B a owl:Class .
                """.formatted(axiom));
        return new Gate(NS, List.of(ontology), List.of(), List.of(), questions, null).run();
    }
}
