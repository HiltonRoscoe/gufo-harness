# gUFO harness

Shared gate for a gUFO specification ontology. A spec repository depends on this library and keeps its own modules, clause map, coverage registry, and competency questions.

Version 0.1.0-SNAPSHOT. Java 25. OWL API 5.1.20, HermiT 1.4.5.519, Jena 4.10.0.

## Modules

| Artifact | Role |
|---|---|
| `com.hiltonroscoe.gufo:gufo-harness` | Profile, HermiT, SHACL, gUFO use rules, competency questions, coverage, publication check. Bundles gUFO 1.0.0 and the gUFO SHACL shapes. |
| `com.hiltonroscoe.gufo:gufo-harness-pdf` | PDF text extraction. Use it when the edition is a PDF. |
| `com.hiltonroscoe.gufo:gufo-harness-html` | HTML and XML text extraction. Use it when the edition is HTML or XML. |
| `com.hiltonroscoe.gufo:gufo-harness-eventb` | Camille translation and the Event-B text check. The core gate does not load it. |

Install locally before a new spec can resolve the dependency:

```powershell
.\mvnw.cmd install
```

## Gate

How the family stereotypes a class is [docs/gufo-use-rules.md](docs/gufo-use-rules.md). The gate runs that audit on the ontology files of the run and fails when a checked class breaks it. The four checks are the particular and then the stereotype, a quality's use of `gufo:hasQualityValue`, a process gloss that is not an event, and a Kind whose direct parent is `gufo:Object` without a comment that no finer gUFO class applies. `scripts/stereotype-audit.mjs` is a text scan and is not this check. The harness does not vendor sibling specification ontologies, so a violation in one of those ontologies fails the build of that repository when its gate loads the file.

`com.hiltonroscoe.gufo.harness.gate.Gate` takes the ontology IRI, the Turtle files, the support ontologies, the shape files, the competency questions, and an optional `CoverageSpec`. `Bundled.gufoOntology()` and `Bundled.gufoShapes()` are the packaged gUFO files. `Gate.withGufo` maps `http://purl.org/nemo/gufo#` to a file you pass, usually `Bundled.gufoOntology()`.

The reference check fails the run when a module imports `https://hiltonroscoe.com/ns/gufo/grove#`, `https://hiltonroscoe.com/ns/gufo/xdm#`, `https://hiltonroscoe.com/ns/gufo/xpath-functions#`, or `https://hiltonroscoe.com/ns/gufo/serialization#` unless that IRI is a support ontology whose file declares a class in the namespace. Declaring one of those classes in the specification namespace fails. Asserting an individual of such a class fails while the owner is missing. A comment that says the owner does not exist yet cannot share a file with the import. The only alignment property is `https://hiltonroscoe.com/ns/gufo/markup#alignsWith`, and only the markup ontology declares it. A `cit:citedEdition` that differs from `cit:modeledEdition` is not an `owl:imports` of that ontology. The citation terms are `https://hiltonroscoe.com/ns/gufo/citation#`.

Competency questions are a Turtle catalog at `https://hiltonroscoe.com/ns/gufo/cq#`, read by `CqCatalog`. An entailment whose expected count is zero does not pass: a negative is either an inconsistency probe (`CqSpec.inconsistency`, assert the forbidden individual and expect HermiT to fail) or an asserted `owl:disjointWith` (`CqSpec.disjoint`). `SiblingOntology.require` fails when the sibling file is missing.

`ProvisionExtractor` reads a pinned HTML or plain-text edition into a section tree, production identifiers, and requirement sentences. It does not assign a phase or a stereotype. Pass `CoverageSpec`'s provisions file as the extractor's requirements table. A recorded `MUST`, `MUST NOT`, `REQUIRED`, `SHALL`, or `SHALL NOT` whose rationale is boilerplate (`not an axiomatizable concept`, `not axiomatized as an ontology element`, `motivational/informative`, `recorded elsewhere`) fails the coverage check.

The ontology IRI is mapped to the first Turtle file so `owl:imports` resolves offline. Put the T-box first and the A-boxes after it.

A module that uses markup classes maps `https://hiltonroscoe.com/ns/gufo/markup#` to the sibling checkout `gufo-markup/ontology/foundational.ttl` as a `SupportOntology`. A citation-record module maps `https://hiltonroscoe.com/ns/gufo/citation#` the same way. `CitationVocabulary.ontologyFile()` is the sibling checkout `gufo-citation/ontology/gufo-citation.ttl`, pinned in `ci/upstream.lock`. Pass that path as a `SupportOntology`. `SimpleIRIMapper` loads the file for `owl:imports`. A reasoned spine does not import the citation vocabulary.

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

`com.hiltonroscoe.gufo.harness.pdf.PdfExtractor` reads a PDF path and reports whether a text layer is present. `com.hiltonroscoe.gufo.harness.html.MarkupExtractor` reads an HTML or XML path chosen by the caller and does not fetch an external DTD. `ProvisionExtractor` is the clause-identity extract: sections, production identifiers, and the document's own requirement words. Neither module chooses filenames for a standard.

`com.hiltonroscoe.gufo.harness.eventb.CamilleToRodin` translates one directory of `.camille` files into a Rodin context or machine save. `CamilleProject.generate` does that into a temporary directory and rejects a development that already contains a Rodin save. `EventBText.check` reads the save and the coverage registry. The row prefix is the caller's, so a specification does not hardcode another specification's prefix. The core gate does not call these classes, and a reasoned module does not import the Event-B vocabulary.

## What stays in the spec repository

The clause map, the modules and A-boxes, the alignment decision for each construct, the manifest, the coverage registry, the competency questions, and any shapes that are not the gUFO shapes. Camille text and an Event-B coverage registry stay in the specification too. The method for those files is the ontologize-spec skill. A new repository from `gufo-spec-archetype` already has the directory contract.
