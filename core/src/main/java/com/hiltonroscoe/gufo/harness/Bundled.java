package com.hiltonroscoe.gufo.harness;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * gUFO 1.0.0 and the gUFO SHACL shapes, packaged in this jar.
 * Callers receive a file path because the OWL API import mapper and Jena
 * read files. The copy is made once per process.
 */
public final class Bundled {

    /** Ontology IRI of gUFO 1.0.0. */
    public static final String GUFO_IRI = "http://purl.org/nemo/gufo#";

    private static final Path GUFO = unpack("gufo.ttl");
    private static final Path SHAPES = unpack("gufo-shapes.ttl");

    private Bundled() {}

    public static Path gufoOntology() {
        return GUFO;
    }

    public static Path gufoShapes() {
        return SHAPES;
    }

    private static Path unpack(String name) {
        Path dir = Path.of(System.getProperty("java.io.tmpdir"), "gufo-harness");
        Path out = dir.resolve(name);
        try {
            Files.createDirectories(dir);
            try (InputStream in = Bundled.class.getResourceAsStream(name)) {
                if (in == null) {
                    throw new IllegalStateException("missing bundled resource " + name);
                }
                Files.copy(in, out, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            return out;
        } catch (IOException e) {
            throw new UncheckedIOException("could not unpack " + name, e);
        }
    }
}
