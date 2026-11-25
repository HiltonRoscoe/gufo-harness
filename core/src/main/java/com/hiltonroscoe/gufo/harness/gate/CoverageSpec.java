package com.hiltonroscoe.gufo.harness.gate;

import com.hiltonroscoe.gufo.harness.CoverageVocabulary;

import java.nio.file.Path;

/**
 * Coverage check for one phase, or for the whole manifest when {@code phase} is blank.
 * <p>
 * The manifest ({@code ontology/clauses.ttl}) is the leaf set. The registry
 * ({@code ontology/coverage.ttl}) has one entry per leaf. Parents are not entries.
 * A leaf with no {@code owningPhase} is checked only by the global run.
 * Manifest and registry terms are {@link CoverageVocabulary}
 * ({@code https://hiltonroscoe.com/ns/gufo/coverage#}). Individuals, and the IRIs named by
 * {@code addressedBy}, stay in the specification ontology.
 * <p>
 * Status is one of {@code encoded}, {@code shacl-encoded}, {@code term-encoded},
 * {@code regex-encoded}, {@code not-applicable}, or {@code recorded}.
 * {@code encoded} must name a term in the loaded ontology on the global check.
 * {@code shacl-encoded} must name a shape in the shapes passed to this gate.
 * {@code term-encoded} and {@code regex-encoded} need the glossary and regex files.
 * {@code not-applicable} is only for a leaf marked {@code numericLimit}.
 * {@code recorded} needs a non-blank {@code nonAxiomatizationRationale}.
 * When a provisions file is supplied, a requirement sentence
 * ({@code MUST}, {@code MUST NOT}, {@code REQUIRED}, {@code SHALL}, {@code SHALL NOT})
 * cannot be closed by a boilerplate rationale.
 *
 * @param manifestFile    clause manifest
 * @param coverageFile    coverage registry
 * @param glossaryFile    glossary, or null when the spec has no term-encoded leaves
 * @param regexFile       content-model layer, or null when the spec has no regex-encoded leaves
 * @param phase           owning phase such as {@code P1}, or null for every leaf
 * @param provisionsFile  requirement table from the provision extractor, or null to skip that check
 */
public record CoverageSpec(
        Path manifestFile,
        Path coverageFile,
        Path glossaryFile,
        Path regexFile,
        String phase,
        Path provisionsFile
) {
    public CoverageSpec(Path manifestFile, Path coverageFile, Path glossaryFile, Path regexFile, String phase) {
        this(manifestFile, coverageFile, glossaryFile, regexFile, phase, null);
    }

    public CoverageSpec {
        if (manifestFile == null || coverageFile == null) {
            throw new IllegalArgumentException("manifest and coverage files are required");
        }
    }

    /** Every leaf, rather than one phase. */
    public boolean global() {
        return phase == null || phase.isBlank();
    }

    /** IRI of a manifest or registry term in the gUFO coverage vocabulary. */
    public String term(String localName) {
        return CoverageVocabulary.term(localName);
    }
}
