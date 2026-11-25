package com.hiltonroscoe.gufo.harness.gate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CoverageContractTest {

    private static final String NS = "http://example.org/spec#";

    @TempDir
    Path dir;

    @Test
    void recordedLeafPassesAndGapsFail() throws Exception {
        Path onto = write("onto.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                ex:Document a owl:Class .
                """);
        Path manifest = write("clauses.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Clause-1 a cov:Clause ; cov:clauseNumber "1" ; cov:isLeaf true ; cov:owningPhase "P1" .
                ex:Clause-2 a cov:Clause ; cov:clauseNumber "2" ; cov:isLeaf true ; cov:owningPhase "P1" .
                ex:Clause-parent a cov:Clause ; cov:clauseNumber "0" ; cov:isLeaf false ; cov:owningPhase "P1" .
                ex:Clause-limit a cov:Clause ; cov:clauseNumber "9" ; cov:isLeaf true ; cov:owningPhase "P1" ;
                    cov:numericLimit true .
                """);
        Path coverage = write("coverage.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Coverage-1 a cov:ClauseCoverage ; cov:clauseNumber "1" ; cov:status "recorded" ;
                    cov:nonAxiomatizationRationale "scope prose" .
                ex:Coverage-limit a cov:ClauseCoverage ; cov:clauseNumber "9" ; cov:status "not-applicable" .
                ex:Coverage-extra a cov:ClauseCoverage ; cov:clauseNumber "99" ; cov:status "recorded" ;
                    cov:nonAxiomatizationRationale "not a leaf" .
                """);
        var result = check(onto, manifest, coverage, null);
        assertTrue(result.missingClauses().contains("2"), result.toString());
        assertTrue(result.fabricatedClauses().contains("99"), result.toString());
        assertTrue(result.passed() == false);
    }

    @Test
    void recordedWithoutRationaleIsInvalid() throws Exception {
        Path onto = write("onto.ttl", "@prefix ex: <http://example.org/spec#> . ex:Document a ex:Document .\n");
        Path manifest = write("clauses.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Clause-1 a cov:Clause ; cov:clauseNumber "1" ; cov:isLeaf true ; cov:owningPhase "P1" .
                """);
        Path coverage = write("coverage.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Coverage-1 a cov:ClauseCoverage ; cov:clauseNumber "1" ; cov:status "recorded" .
                """);
        var result = check(onto, manifest, coverage, null);
        assertTrue(result.invalidClauses().contains("1 (recorded; rationale missing)"), result.toString());
    }

    @Test
    void encodedMustResolveOnTheGlobalCheck() throws Exception {
        Path onto = write("onto.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                ex:Document a owl:Class .
                """);
        Path manifest = write("clauses.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Clause-1 a cov:Clause ; cov:clauseNumber "1" ; cov:isLeaf true ; cov:owningPhase "P1" .
                """);
        Path coverage = write("coverage.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Coverage-1 a cov:ClauseCoverage ; cov:clauseNumber "1" ; cov:status "encoded" ;
                    cov:addressedBy ex:Document .
                """);
        var pass = check(onto, manifest, coverage, null);
        assertTrue(pass.passed(), pass.toString());

        Path missing = write("missing.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Coverage-1 a cov:ClauseCoverage ; cov:clauseNumber "1" ; cov:status "encoded" ;
                    cov:addressedBy ex:Absent .
                """);
        var fail = check(onto, manifest, missing, null);
        assertTrue(fail.invalidClauses().contains("1 (encoded; addressedBy unresolved)"), fail.toString());
    }

    @Test
    void unknownStatusIsInvalid() throws Exception {
        Path onto = write("onto.ttl", "@prefix owl: <http://www.w3.org/2002/07/owl#> . <http://example.org/spec#Document> a owl:Class .\n");
        Path manifest = write("clauses.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Clause-1 a cov:Clause ; cov:clauseNumber "1" ; cov:isLeaf true ; cov:owningPhase "P1" .
                """);
        Path coverage = write("coverage.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Coverage-1 a cov:ClauseCoverage ; cov:clauseNumber "1" ; cov:status "guessed" .
                """);
        var result = check(onto, manifest, coverage, null);
        assertTrue(result.invalidClauses().contains("1 (unknown status: guessed)"), result.toString());
    }

    @Test
    void aDuplicateRegistryEntryIsInvalid() throws Exception {
        Path onto = write("onto.ttl", "@prefix owl: <http://www.w3.org/2002/07/owl#> . <http://example.org/spec#Document> a owl:Class .\n");
        Path manifest = write("clauses.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Clause-1 a cov:Clause ; cov:clauseNumber "1" ; cov:isLeaf true ; cov:owningPhase "P1" .
                """);
        Path coverage = write("coverage.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Coverage-1 a cov:ClauseCoverage ; cov:clauseNumber "1" ; cov:status "recorded" ;
                    cov:nonAxiomatizationRationale "first" .
                ex:Coverage-1b a cov:ClauseCoverage ; cov:clauseNumber "1" ; cov:status "recorded" ;
                    cov:nonAxiomatizationRationale "second" .
                """);
        var result = check(onto, manifest, coverage, null);
        assertTrue(result.invalidClauses().contains("1 (duplicate registry entry)"), result.toString());
    }

    @Test
    void aLeafWithNoPhaseIsOutsideAPhaseFilter() throws Exception {
        Path onto = write("onto.ttl", "@prefix owl: <http://www.w3.org/2002/07/owl#> . <http://example.org/spec#Document> a owl:Class .\n");
        Path manifest = write("clauses.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Clause-1 a cov:Clause ; cov:clauseNumber "1" ; cov:isLeaf true .
                """);
        Path coverage = write("coverage.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Coverage-1 a cov:ClauseCoverage ; cov:clauseNumber "1" ; cov:status "recorded" ;
                    cov:nonAxiomatizationRationale "no phase" .
                """);
        var phase = check(onto, manifest, coverage, "P1");
        assertTrue(phase.expectedClauses().isEmpty(), phase.toString());
        assertTrue(phase.passed(), phase.toString());
        var global = check(onto, manifest, coverage, null);
        assertTrue(global.expectedClauses().contains("1"), global.toString());
        assertTrue(global.passed(), global.toString());
    }

    @Test
    void aMustCannotBeClosedByABoilerplateRationale() throws Exception {
        Path onto = write("onto.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix owl: <http://www.w3.org/2002/07/owl#> .
                ex:Document a owl:Class .
                """);
        Path manifest = write("clauses.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Clause-1 a cov:Clause ; cov:clauseNumber "1" ; cov:isLeaf true ; cov:owningPhase "P1" .
                ex:Clause-2 a cov:Clause ; cov:clauseNumber "2" ; cov:isLeaf true ; cov:owningPhase "P1" .
                """);
        Path coverage = write("coverage.ttl", """
                @prefix ex: <http://example.org/spec#> .
                @prefix cov: <https://hiltonroscoe.com/ns/gufo/coverage#> .
                ex:Coverage-1 a cov:ClauseCoverage ; cov:clauseNumber "1" ; cov:status "recorded" ;
                    cov:nonAxiomatizationRationale "not an axiomatizable concept" .
                ex:Coverage-2 a cov:ClauseCoverage ; cov:clauseNumber "2" ; cov:status "recorded" ;
                    cov:nonAxiomatizationRationale "The longest-match rule is inexpressible in OWL 2 DL." .
                """);
        Path provisions = write("provisions.tsv", """
                1\tMUST\tA processor MUST accept a well-formed document.
                2\tMUST\tA processor MUST report a fatal error.
                """);
        var spec = new CoverageSpec(manifest, coverage, null, null, null, provisions);
        var result = new Gate(NS, List.of(onto), List.of(), List.of(), List.of(), spec).runCoverageCheck();
        assertTrue(result.invalidClauses().contains("1 (recorded; requirement closed by a boilerplate rationale)"),
                result.toString());
        assertTrue(result.invalidClauses().stream().noneMatch(item -> item.startsWith("2 ")), result.toString());
    }

    private GateResult.CoverageResult check(Path onto, Path manifest, Path coverage, String phase) throws Exception {
        var spec = new CoverageSpec(manifest, coverage, null, null, phase);
        var gate = new Gate(NS, List.of(onto), List.of(), List.of(), List.of(), spec);
        return gate.runCoverageCheck();
    }

    private Path write(String name, String body) throws Exception {
        Path path = dir.resolve(name);
        Files.writeString(path, body);
        return path;
    }
}
