# gUFO harness

Shared gate for a gUFO specification ontology. A spec repository depends on this library and keeps its own modules, clause map, coverage registry, and competency questions.

Version 0.1.0-SNAPSHOT. Java 25. OWL API 5.1.20, HermiT 1.4.5.519, Jena 4.10.0.

## Modules

| Artifact | Role |
|---|---|
| `com.hiltonroscoe.gufo:gufo-harness` | Profile, HermiT, SHACL, gUFO use rules, competency questions, coverage, publication check. Bundles gUFO 1.0.0 and the gUFO SHACL shapes. |
| `com.hiltonroscoe.gufo:gufo-harness-pdf` | PDF text extraction. Use it when the edition is a PDF. |
| `com.hiltonroscoe.gufo:gufo-harness-html` | HTML and XML text extraction. Use it when the edition is HTML or XML. |

Install locally before a new spec can resolve the dependency:

```powershell
.\mvnw.cmd install
```

## Gate

How the family stereotypes a class is [docs/gufo-use-rules.md](docs/gufo-use-rules.md). The gate runs that audit on the ontology files of the run and fails when a checked class breaks it. The four checks are the particular and then the stereotype, a quality's use of `gufo:hasQualityValue`, a process gloss that is not an event, and a Kind whose direct parent is `gufo:Object` without a comment that no finer gUFO class applies. `scripts/stereotype-audit.mjs` is a text scan and is not this check. The harness does not vendor sibling specification ontologies, so a violation in one of those ontologies fails the build of that repository when its gate loads the file.

`com.hiltonroscoe.gufo.harness.gate.Gate` takes the ontology IRI, the Turtle files, the support ontologies, the shape files, the competency questions, and an optional `CoverageSpec`. `Bundled.gufoOntology()` and `Bundled.gufoShapes()` are the packaged gUFO files. `Gate.withGufo` maps `http://purl.org/nemo/gufo#` to a file you pass, usually `Bundled.gufoOntology()`.

The ontology IRI is mapped to the first Turtle file so `owl:imports` resolves offline. Put the T-box first and the A-boxes after it.

Coverage terms come from `com.hiltonroscoe.gufo:gufo-coverage`. `CoverageVocabulary` reads that jar, and the term namespace is `https://hiltonroscoe.com/ns/gufo/coverage#`: `Clause`, `clauseNumber`, `isLeaf`, `owningPhase`, `numericLimit`, `ClauseCoverage`, `status`, `addressedBy`, `shaclValidatedBy`, `termEncodedBy`, `regexEncodedBy`, and `nonAxiomatizationRationale`. Manifest and registry individuals stay in the specification namespace and use the local-name form `Coverage-`. `addressedBy` names a term of the specification ontology. A reasoned module declares `clauseNumber` at the coverage IRI and does not import the vocabulary.

The closed status set is `encoded`, `shacl-encoded`, `term-encoded`, `regex-encoded`, `not-applicable`, and `recorded`.

- `encoded` must point `addressedBy` at a term in the loaded ontology. That resolution runs on the global check, when `phase` is null.
- `shacl-encoded` must point `shaclValidatedBy` at a shape in the shape files passed to that gate run.
- `term-encoded` requires the glossary file. `regex-encoded` requires the regex-layer file. Pass null for a spec that does not use them.
- `not-applicable` is valid only on a leaf marked `numericLimit`.
- `recorded` requires a non-blank `nonAxiomatizationRationale`.
- A leaf with no `owningPhase` is included in the global check and in no phase check.
- A registry entry whose clause number is not a leaf fails the check. A duplicate clause number fails the check.

`PublicationTransform` counts and strips triples of the spec's `specQuote` IRI. Committed Turtle must contain none.

Glossary generation, content-model automata, and infoset lowering stay in the spec that needs them. They are not in this library.

## Extraction

`com.hiltonroscoe.gufo.harness.pdf.PdfExtractor` reads a PDF path and reports whether a text layer is present. `com.hiltonroscoe.gufo.harness.html.MarkupExtractor` reads an HTML or XML path chosen by the caller and does not fetch an external DTD. Neither module chooses filenames for a standard.

## What stays in the spec repository

The clause map, the modules and A-boxes, the alignment decision for each construct, the manifest, the coverage registry, the competency questions, and any shapes that are not the gUFO shapes. The method for those files is the ontologize-spec skill. A new repository from `gufo-spec-archetype` already has the directory contract.
