package com.hiltonroscoe.gufo.harness;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.OWL;
import org.apache.jena.vocabulary.RDF;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoverageVocabularyTest {

    @Test
    void dependencySuppliesTheCoverageOntology() throws Exception {
        Model model = ModelFactory.createDefaultModel();
        try (InputStream in = CoverageVocabulary.open()) {
            model.read(in, CoverageVocabulary.NAMESPACE, "TTL");
        }
        Resource ontology = model.createResource(CoverageVocabulary.NAMESPACE);
        assertTrue(model.contains(ontology, RDF.type, OWL.Ontology));
        assertEquals(CoverageVocabulary.NAMESPACE + "Clause", CoverageVocabulary.term("Clause"));
        assertTrue(model.contains(resource(model, "Clause"), RDF.type, OWL.Class));
        assertTrue(model.contains(resource(model, "ClauseCoverage"), RDF.type, OWL.Class));
        assertTrue(model.contains(resource(model, "clauseNumber"), RDF.type, OWL.AnnotationProperty));
        assertTrue(model.contains(resource(model, "status"), RDF.type, OWL.AnnotationProperty));
        assertTrue(model.contains(resource(model, "addressedBy"), RDF.type, OWL.AnnotationProperty));
        assertTrue(model.contains(resource(model, "isLeaf"), RDF.type, OWL.DatatypeProperty));
        assertTrue(model.contains(resource(model, "numericLimit"), RDF.type, OWL.DatatypeProperty));
    }

    private static Resource resource(Model model, String localName) {
        return model.createResource(CoverageVocabulary.term(localName));
    }
}
