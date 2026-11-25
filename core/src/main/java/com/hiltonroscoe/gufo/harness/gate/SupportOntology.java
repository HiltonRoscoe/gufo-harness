package com.hiltonroscoe.gufo.harness.gate;

import java.nio.file.Path;

/**
 * A support ontology loaded with the module under test.
 * The IRI is mapped to the local file so {@code owl:imports} resolves offline.
 *
 * @param iri  ontology IRI, for example {@link com.hiltonroscoe.gufo.harness.Bundled#GUFO_IRI}
 * @param file local Turtle file
 */
public record SupportOntology(String iri, Path file) {}
