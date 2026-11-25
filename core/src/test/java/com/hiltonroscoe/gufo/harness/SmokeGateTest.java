package com.hiltonroscoe.gufo.harness;

import com.hiltonroscoe.gufo.harness.gate.CqSpec;
import com.hiltonroscoe.gufo.harness.gate.Gate;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SmokeGateTest {

    private static final String NS = "https://hiltonroscoe.com/ns/gufo/harness-fixture#";

    @Test
    void bundledGufoPassesTheGateOnOneKind() throws Exception {
        Path ontology = Path.of("src/test/resources/fixture/smoke.ttl");
        var cqs = List.of(
                new CqSpec("functional-complex", """
                        PREFIX gufo: <http://purl.org/nemo/gufo#>
                        PREFIX fix: <https://hiltonroscoe.com/ns/gufo/harness-fixture#>
                        PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
                        ASK WHERE {
                            fix:Document rdfs:subClassOf gufo:FunctionalComplex .
                            gufo:FunctionalComplex rdfs:subClassOf gufo:Object
                        }
                        """, 1),
                new CqSpec("one-kind", """
                        PREFIX gufo: <http://purl.org/nemo/gufo#>
                        SELECT ?c WHERE {
                            ?c a gufo:Kind .
                            FILTER(STRSTARTS(STR(?c), "https://hiltonroscoe.com/ns/gufo/harness-fixture#"))
                        }
                        """, 1)
        );
        var gate = Gate.withGufo(NS, List.of(ontology), Bundled.gufoOntology(),
                List.of(Bundled.gufoShapes()), cqs, null);
        var result = gate.run();
        assertTrue(result.passed(), result.report());
    }
}
