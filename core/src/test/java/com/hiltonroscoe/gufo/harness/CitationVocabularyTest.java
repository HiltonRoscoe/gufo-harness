package com.hiltonroscoe.gufo.harness;

import com.hiltonroscoe.gufo.harness.gate.CqSpec;
import com.hiltonroscoe.gufo.harness.gate.Gate;
import com.hiltonroscoe.gufo.harness.gate.SupportOntology;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.OWL;
import org.apache.jena.vocabulary.RDF;
import org.junit.jupiter.api.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.util.SimpleIRIMapper;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CitationVocabularyTest {

    private static final String FIXTURE = "https://hiltonroscoe.com/ns/gufo/harness-fixture/citation#";
    private static final Path MODULE = Path.of("src/test/resources/fixture/citation-import.ttl");

    @Test
    void projectRootSelectsTheSiblingBesideThatDirectory() {
        String previous = System.getProperty("project.root");
        Path repo = Path.of("").toAbsolutePath();
        if ("core".equals(String.valueOf(repo.getFileName()))) {
            repo = repo.getParent();
        }
        System.setProperty("project.root", repo.toString());
        try {
            Path file = CitationVocabulary.ontologyFile();
            assertEquals(
                    repo.resolve(Path.of("..", "gufo-citation", "ontology", "gufo-citation.ttl")).normalize(),
                    file.toAbsolutePath().normalize());
        } finally {
            if (previous == null) {
                System.clearProperty("project.root");
            } else {
                System.setProperty("project.root", previous);
            }
        }
    }

    @Test
    void siblingCheckoutIsTheCitationVocabulary() {
        Path file = CitationVocabulary.ontologyFile();
        String portable = file.toString().replace('\\', '/');
        assertTrue(portable.endsWith("gufo-citation/ontology/gufo-citation.ttl"), portable);

        Model model = ModelFactory.createDefaultModel();
        model.read(file.toUri().toString());
        var ontology = model.createResource(CitationVocabulary.NAMESPACE);
        assertTrue(model.contains(ontology, RDF.type, OWL.Ontology));
        assertTrue(model.contains(resource(model, "citedEdition"), RDF.type, OWL.DatatypeProperty));
        assertTrue(model.contains(resource(model, "citedEdition"), RDF.type, OWL.FunctionalProperty));
        assertTrue(model.contains(resource(model, "modeledBy"), RDF.type, OWL.ObjectProperty));
        assertTrue(model.contains(resource(model, "modeledEdition"), RDF.type, OWL.DatatypeProperty));
        assertTrue(model.contains(resource(model, "modeledEdition"), RDF.type, OWL.FunctionalProperty));
        assertFalse(model.contains(null, RDF.type, OWL.Class));
        assertFalse(model.contains(null, RDF.type,
                model.createResource("http://www.w3.org/2002/07/owl#NamedIndividual")));
    }

    @Test
    void simpleIriMapperResolvesTheCitationImportLocally() throws Exception {
        Path citation = CitationVocabulary.ontologyFile();
        OWLOntologyManager manager = OWLManager.createOWLOntologyManager();
        manager.getIRIMappers().add(new SimpleIRIMapper(
                IRI.create(CitationVocabulary.NAMESPACE), IRI.create(citation.toUri())));
        manager.getIRIMappers().add(new SimpleIRIMapper(
                IRI.create(Bundled.GUFO_IRI), IRI.create(Bundled.gufoOntology().toUri())));

        OWLOntology ontology = manager.loadOntologyFromOntologyDocument(MODULE.toFile());
        OWLOntology imported = null;
        for (var decl : ontology.getImportsDeclarations()) {
            if (decl.getIRI().toString().equals(CitationVocabulary.NAMESPACE)) {
                imported = manager.getImportedOntology(decl);
            }
        }
        assertNotNull(imported);
        Path document = Path.of(manager.getOntologyDocumentIRI(imported).toURI());
        assertEquals(citation.toAbsolutePath().normalize(), document.toAbsolutePath().normalize());
        assertEquals(CitationVocabulary.NAMESPACE,
                imported.getOntologyID().getOntologyIRI().orElseThrow().toString());
        assertTrue(imported.getClassesInSignature().isEmpty());
        assertTrue(imported.getIndividualsInSignature().isEmpty());
    }

    @Test
    void gateMapsTheCitationIriAsASupportOntology() throws Exception {
        var support = List.of(
                new SupportOntology(Bundled.GUFO_IRI, Bundled.gufoOntology()),
                new SupportOntology(CitationVocabulary.NAMESPACE, CitationVocabulary.ontologyFile()));
        var cqs = List.of(new CqSpec("cited-and-modeled-editions", """
                PREFIX cit: <https://hiltonroscoe.com/ns/gufo/citation#>
                PREFIX fix: <https://hiltonroscoe.com/ns/gufo/harness-fixture/citation#>
                PREFIX owl: <http://www.w3.org/2002/07/owl#>
                ASK WHERE {
                    fix:isoIec10744 cit:citedEdition "1992" ;
                                    cit:modeledBy fix:hytime .
                    fix:hytime cit:modeledEdition "1997" .
                    cit:citedEdition a owl:DatatypeProperty, owl:FunctionalProperty .
                    cit:modeledBy a owl:ObjectProperty .
                    cit:modeledEdition a owl:DatatypeProperty, owl:FunctionalProperty .
                }
                """, 1));
        var gate = new Gate(FIXTURE, List.of(MODULE), support, List.of(Bundled.gufoShapes()), cqs, null);
        var result = gate.run();
        assertTrue(result.passed(), result.report());
    }

    private static Resource resource(Model model, String localName) {
        return model.createResource(CitationVocabulary.NAMESPACE + localName);
    }
}
