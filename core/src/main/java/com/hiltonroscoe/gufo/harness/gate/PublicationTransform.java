package com.hiltonroscoe.gufo.harness.gate;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Statement;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Counts and removes {@code specQuote} triples. Committed Turtle uses original
 * wording. The annotation is for local fidelity checks and must not be published.
 */
public final class PublicationTransform {

    private PublicationTransform() {}

    /**
     * Count triples of {@code specQuoteIri} across the given Turtle files.
     */
    public static long countSpecQuotes(String specQuoteIri, List<Path> files) {
        Model model = load(files);
        Property specQuote = model.createProperty(specQuoteIri);
        return model.listStatements(null, specQuote, (RDFNode) null).toList().size();
    }

    /**
     * Write the files to {@code output} with every {@code specQuoteIri} triple removed.
     *
     * @return the number of triples removed
     */
    public static long stripSpecQuotes(String specQuoteIri, List<Path> inputs, Path output) throws IOException {
        Model model = load(inputs);
        Property specQuote = model.createProperty(specQuoteIri);
        List<Statement> toRemove = model.listStatements(null, specQuote, (RDFNode) null).toList();
        model.remove(toRemove);
        try (OutputStream out = Files.newOutputStream(output)) {
            model.write(out, "TURTLE");
        }
        return toRemove.size();
    }

    private static Model load(List<Path> files) {
        Model model = ModelFactory.createDefaultModel();
        for (Path file : files) {
            model.read(file.toUri().toString());
        }
        return model;
    }
}
