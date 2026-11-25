package com.hiltonroscoe.gufo.harness.gate;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.ResIterator;
import org.apache.jena.rdf.model.Resource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Reads the competency-question catalog. The gate executes this file.
 * A Java {@link CqSpec} list is the same records, not a second copy of the questions.
 * <p>
 * Terms live at {@code https://hiltonroscoe.com/ns/gufo/cq#}: {@code Question},
 * {@code id}, {@code sparql}, {@code expectedCount}, {@code polarity}
 * ({@code positive} or {@code negative}), {@code form}
 * ({@code entailment}, {@code inconsistency}, or {@code disjoint}),
 * {@code probe}, {@code left}, and {@code right}.
 * A negative entailment, including an ASK whose expected answer is false,
 * is rejected. A negative is an inconsistency probe or an asserted
 * {@code owl:disjointWith}.
 */
public final class CqCatalog {

    public static final String NAMESPACE = "https://hiltonroscoe.com/ns/gufo/cq#";

    private CqCatalog() {}

    public static List<CqSpec> read(Path catalog) throws IOException {
        Model model = ModelFactory.createDefaultModel();
        model.read(catalog.toUri().toString(), "TTL");
        var question = model.createResource(NAMESPACE + "Question");
        var questions = new ArrayList<CqSpec>();
        ResIterator it = model.listSubjectsWithProperty(model.createProperty("http://www.w3.org/1999/02/22-rdf-syntax-ns#type"), question);
        while (it.hasNext()) {
            questions.add(toSpec(it.next()));
        }
        questions.sort(Comparator.comparing(CqSpec::id));
        return List.copyOf(questions);
    }

    private static CqSpec toSpec(Resource question) {
        String id = literal(question, "id");
        String polarity = literal(question, "polarity");
        String form = literal(question, "form");
        String sparql = literal(question, "sparql");
        String probe = literal(question, "probe");
        String left = iri(question, "left");
        String right = iri(question, "right");
        int expected = expected(question);
        if (form == null || form.isBlank()) {
            form = "entailment";
        }
        if ("negative".equals(polarity) && "entailment".equals(form)) {
            expected = 0;
        }
        if ("inconsistency".equals(form)) {
            return CqSpec.inconsistency(id, probe == null ? "" : probe);
        }
        if ("disjoint".equals(form)) {
            return CqSpec.disjoint(id, left, right);
        }
        return new CqSpec(id, sparql == null ? "" : sparql, expected, "entailment", null, null, null);
    }

    private static int expected(Resource question) {
        var property = question.getModel().createProperty(NAMESPACE + "expectedCount");
        var statement = question.getProperty(property);
        if (statement == null || !statement.getObject().isLiteral()) {
            return 1;
        }
        return statement.getInt();
    }

    private static String literal(Resource question, String name) {
        var statement = question.getProperty(question.getModel().createProperty(NAMESPACE + name));
        if (statement == null || !statement.getObject().isLiteral()) {
            return null;
        }
        return statement.getString();
    }

    private static String iri(Resource question, String name) {
        var statement = question.getProperty(question.getModel().createProperty(NAMESPACE + name));
        if (statement == null || !statement.getObject().isURIResource()) {
            return null;
        }
        return statement.getResource().getURI();
    }
}
