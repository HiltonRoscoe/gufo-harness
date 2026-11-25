package com.hiltonroscoe.gufo.harness.gate;

import com.hiltonroscoe.gufo.harness.Bundled;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UseRulesGateTest {

    private static final String NS = "https://hiltonroscoe.com/ns/gufo/use-rules-fixture#";

    @Test
    void conformingOntologyPassesTheGate() throws Exception {
        var result = run("conforming.ttl");
        assertTrue(result.passed(), result.report());
    }

    @Test
    void missingStereotypeFailsTheGate() throws Exception {
        var result = run("no-stereotype.ttl");
        assertViolation(result, List.of(
                "[stereotype] " + NS + "BasicDocument does not assert a gUFO stereotype"));
    }

    @Test
    void missingParticularFailsTheGate() throws Exception {
        var result = run("no-particular.ttl");
        assertViolation(result, List.of(
                "[particular] " + NS + "Floating does not name a particular"));
    }

    @Test
    void qualityWithoutHasQualityValueFailsTheGate() throws Exception {
        var result = run("quality-without-value.ttl");
        assertViolation(result, List.of(
                "[quality] " + NS + "AttributeValue does not use gufo:hasQualityValue"));
    }

    @Test
    void processGlossThatIsNotAnEventFailsTheGate() throws Exception {
        var result = run("process-gloss.ttl");
        assertViolation(result, List.of(
                "[process] " + NS + "AuxiliaryProcess gloss is a process but the class is not an event",
                "[process] " + NS + "SdifPacker gloss is a process but the class is not an event"));
    }

    @Test
    void kindOfObjectWithoutAReasonFailsTheGate() throws Exception {
        var result = run("kind-of-object.ttl");
        assertViolation(result, List.of(
                "[object-kind] " + NS + "MarkerList is a Kind of gufo:Object without a comment that no finer gUFO class applies",
                "[object-kind] " + NS + "Publication is a Kind of gufo:Object without a comment that no finer gUFO class applies"));
    }

    @Test
    void stereotypeThatDoesNotMatchTheParticularFailsTheGate() throws Exception {
        var result = run("stereotype-mismatch.ttl");
        assertViolation(result, List.of(
                "[stereotype] " + NS + "Traversal stereotype EventType does not match particular object"));
    }

    private static void assertViolation(GateResult result, List<String> violations) {
        assertTrue(result.profile().passed(), result.report());
        assertTrue(result.reasoner().passed(), result.report());
        assertTrue(result.shacl().passed(), result.report());
        assertFalse(result.passed(), result.report());
        assertEquals(violations, result.useRules().violations(), result.report());
    }

    private static GateResult run(String file) throws Exception {
        Path ontology = Path.of("src/test/resources/fixture/use-rules", file);
        return Gate.withGufo(NS, List.of(ontology), Bundled.gufoOntology(),
                List.of(Bundled.gufoShapes()), List.of(), null).run();
    }
}
