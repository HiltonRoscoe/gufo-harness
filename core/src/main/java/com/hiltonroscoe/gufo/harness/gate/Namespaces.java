package com.hiltonroscoe.gufo.harness.gate;

/**
 * Spec namespace checks shared by the gate and the coverage registry.
 */
public final class Namespaces {

    private Namespaces() {}

    /**
     * Return the namespace when it can be used as a Turtle and SPARQL IRI prefix.
     * It must end in {@code #} or {@code /} and must not contain whitespace or quotes.
     */
    public static String require(String namespace) {
        if (namespace == null || namespace.isBlank()) {
            throw new IllegalArgumentException("namespace is required");
        }
        if (!namespace.endsWith("#") && !namespace.endsWith("/")) {
            throw new IllegalArgumentException("namespace must end with '#' or '/': " + namespace);
        }
        for (int i = 0; i < namespace.length(); i++) {
            char ch = namespace.charAt(i);
            if (ch == '<' || ch == '>' || ch == '"' || Character.isWhitespace(ch)) {
                throw new IllegalArgumentException("namespace contains a character that breaks a SPARQL IRI: " + namespace);
            }
        }
        return namespace;
    }
}
