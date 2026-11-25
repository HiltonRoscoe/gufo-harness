package com.hiltonroscoe.gufo.harness.gate;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.rdf.model.Statement;
import org.apache.jena.rdf.model.StmtIterator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Reference-procedure checks that fail the build.
 * <p>
 * A named shared owner is imported only when a support file declares a class in
 * that namespace. The specification does not declare those classes, and it does
 * not assert an individual of them while the owner is missing. The only
 * alignment property is {@code https://hiltonroscoe.com/ns/gufo/markup#alignsWith},
 * declared in the markup ontology. A citation whose cited edition differs from
 * the modeled edition is not an {@code owl:imports} of that ontology.
 */
public final class ReferenceAudit {

    public static final String MARKUP = "https://hiltonroscoe.com/ns/gufo/markup#";
    public static final String ALIGNS_WITH = MARKUP + "alignsWith";
    public static final String GROVE = "https://hiltonroscoe.com/ns/gufo/grove#";
    public static final String XDM = "https://hiltonroscoe.com/ns/gufo/xdm#";
    public static final String FUNCTIONS = "https://hiltonroscoe.com/ns/gufo/xpath-functions#";
    public static final String SERIALIZATION = "https://hiltonroscoe.com/ns/gufo/serialization#";
    public static final String CITATION = "https://hiltonroscoe.com/ns/gufo/citation#";

    public static final List<String> OWNERS = List.of(GROVE, XDM, FUNCTIONS, SERIALIZATION);

    private static final String RDF_TYPE = "http://www.w3.org/1999/02/22-rdf-syntax-ns#type";
    private static final String OWL_IMPORTS = "http://www.w3.org/2002/07/owl#imports";
    private static final String OWL_CLASS = "http://www.w3.org/2002/07/owl#Class";
    private static final String OWL_OBJECT_PROPERTY = "http://www.w3.org/2002/07/owl#ObjectProperty";

    private ReferenceAudit() {}

    /**
     * Owner IRIs that a specification file imports and that no support file
     * covers with a class declaration. The gate maps each one to an empty
     * document so the OWL load can report this check instead of aborting.
     */
    public static List<String> unsatisfiedImports(List<Path> ontologyFiles, List<SupportOntology> support)
            throws IOException {
        var missing = new ArrayList<String>();
        for (String owner : OWNERS) {
            if (importsOwner(ontologyFiles, owner) && !declaresClass(supportFile(support, owner), owner)) {
                missing.add(owner);
            }
        }
        return missing;
    }

    public static List<String> check(String ontologyIri, List<Path> ontologyFiles, List<SupportOntology> support)
            throws IOException {
        var violations = new ArrayList<String>();
        var files = new ArrayList<Model>();
        for (Path file : ontologyFiles) {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            Model model = read(file);
            files.add(model);
            boolean saysMissing = saysOwnerDoesNotExist(text);
            for (String imported : imports(model)) {
                String owner = ownerOf(imported);
                if (owner == null) {
                    continue;
                }
                if (saysMissing) {
                    violations.add("[owner] imports " + owner + " and the module says the owner does not exist yet");
                }
                if (!declaresClass(supportFile(support, owner), owner)) {
                    violations.add("[owner] imports " + owner + " but that owner does not declare a class");
                }
            }
            for (String declared : typed(model, OWL_CLASS)) {
                String owner = ownerNamespace(declared);
                if (owner != null && !ownedHere(ontologyIri, owner)) {
                    violations.add("[owner] declares " + declared + " in the specification namespace");
                }
            }
            for (Statement st : types(model)) {
                if (!st.getObject().isURIResource()) {
                    continue;
                }
                String type = st.getObject().asResource().getURI();
                String owner = ownerNamespace(type);
                if (owner == null || ownedHere(ontologyIri, owner)) {
                    continue;
                }
                if (OWL_CLASS.equals(type) || OWL_OBJECT_PROPERTY.equals(type)) {
                    continue;
                }
                if (!declaresClass(supportFile(support, owner), owner)) {
                    violations.add("[owner] asserts an individual of " + type + " while that owner is missing");
                }
            }
            for (String property : typed(model, OWL_OBJECT_PROPERTY)) {
                if (!isAlignsWith(property)) {
                    continue;
                }
                if (!ALIGNS_WITH.equals(property) || !ownedHere(ontologyIri, MARKUP)) {
                    violations.add("[alignsWith] declares " + property
                            + "; the only alignment property is " + ALIGNS_WITH);
                }
            }
        }
        violations.addAll(editionImports(files));
        return violations;
    }

    private static List<String> editionImports(List<Model> files) {
        Model union = ModelFactory.createDefaultModel();
        for (Model file : files) {
            union.add(file);
        }
        var cited = union.createProperty(CITATION + "citedEdition");
        var modeledBy = union.createProperty(CITATION + "modeledBy");
        var modeledEdition = union.createProperty(CITATION + "modeledEdition");
        var violations = new ArrayList<String>();
        Set<String> seen = new LinkedHashSet<>();
        StmtIterator editions = union.listStatements(null, cited, (RDFNode) null);
        while (editions.hasNext()) {
            Statement edition = editions.next();
            if (!edition.getSubject().isResource() || !edition.getObject().isLiteral()) {
                continue;
            }
            Statement pointer = edition.getSubject().getProperty(modeledBy);
            if (pointer == null || !pointer.getObject().isURIResource()) {
                continue;
            }
            Resource ontology = pointer.getResource();
            Statement modeled = ontology.getProperty(modeledEdition);
            if (modeled == null || !modeled.getObject().isLiteral()) {
                continue;
            }
            String citedText = edition.getString().trim();
            String modeledText = modeled.getString().trim();
            if (citedText.equals(modeledText)) {
                continue;
            }
            String target = ontology.getURI();
            if (!seen.add(target + "\n" + citedText + "\n" + modeledText)) {
                continue;
            }
            for (Model file : files) {
                if (imports(file).contains(target)) {
                    violations.add("[edition] imports " + target
                            + " but cited edition \"" + citedText
                            + "\" is not modeled edition \"" + modeledText + "\"");
                }
            }
        }
        return violations;
    }

    private static boolean importsOwner(List<Path> files, String owner) throws IOException {
        for (Path file : files) {
            if (imports(read(file)).contains(owner)) {
                return true;
            }
        }
        return false;
    }

    private static Path supportFile(List<SupportOntology> support, String owner) {
        if (support == null) {
            return null;
        }
        for (SupportOntology item : support) {
            if (owner.equals(item.iri())) {
                return item.file();
            }
        }
        return null;
    }

    static boolean declaresClass(Path file, String owner) throws IOException {
        if (file == null || !Files.isRegularFile(file)) {
            return false;
        }
        Model model = read(file);
        for (String declared : typed(model, OWL_CLASS)) {
            if (declared.startsWith(owner)) {
                return true;
            }
        }
        return false;
    }

    private static boolean saysOwnerDoesNotExist(String turtle) {
        for (String line : turtle.split("\\R")) {
            int hash = line.indexOf('#');
            if (hash >= 0 && line.substring(hash).toLowerCase().contains("does not exist yet")) {
                return true;
            }
        }
        return false;
    }

    private static boolean ownedHere(String ontologyIri, String ownerNamespace) {
        return ontologyIri != null && (ontologyIri.equals(ownerNamespace) || ontologyIri.startsWith(ownerNamespace));
    }

    private static String ownerOf(String importIri) {
        for (String owner : OWNERS) {
            if (owner.equals(importIri)) {
                return owner;
            }
        }
        return null;
    }

    private static String ownerNamespace(String iri) {
        for (String owner : OWNERS) {
            if (iri.startsWith(owner)) {
                return owner;
            }
        }
        return null;
    }

    private static boolean isAlignsWith(String iri) {
        return iri.endsWith("#alignsWith") || iri.endsWith("/alignsWith");
    }

    private static List<String> imports(Model model) {
        var found = new ArrayList<String>();
        StmtIterator it = model.listStatements(null, model.createProperty(OWL_IMPORTS), (RDFNode) null);
        while (it.hasNext()) {
            RDFNode object = it.next().getObject();
            if (object.isURIResource()) {
                found.add(object.asResource().getURI());
            }
        }
        return found;
    }

    private static List<String> typed(Model model, String type) {
        var found = new ArrayList<String>();
        for (Statement st : types(model)) {
            if (st.getObject().isURIResource()
                    && type.equals(st.getObject().asResource().getURI())
                    && st.getSubject().isURIResource()) {
                found.add(st.getSubject().getURI());
            }
        }
        return found;
    }

    private static List<Statement> types(Model model) {
        var found = new ArrayList<Statement>();
        StmtIterator it = model.listStatements(null, model.createProperty(RDF_TYPE), (RDFNode) null);
        while (it.hasNext()) {
            found.add(it.next());
        }
        return found;
    }

    private static Model read(Path file) throws IOException {
        Model model = ModelFactory.createDefaultModel();
        model.read(file.toUri().toString(), "TTL");
        return model;
    }
}
