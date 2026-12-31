package com.hiltonroscoe.gufo.harness.gate;

import org.semanticweb.owlapi.model.AxiomType;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLAnnotationAssertionAxiom;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLClassExpression;
import org.semanticweb.owlapi.model.OWLDataAllValuesFrom;
import org.semanticweb.owlapi.model.OWLDataExactCardinality;
import org.semanticweb.owlapi.model.OWLDataMinCardinality;
import org.semanticweb.owlapi.model.OWLDataProperty;
import org.semanticweb.owlapi.model.OWLDataPropertyDomainAxiom;
import org.semanticweb.owlapi.model.OWLDataPropertyExpression;
import org.semanticweb.owlapi.model.OWLDataSomeValuesFrom;
import org.semanticweb.owlapi.model.OWLEquivalentClassesAxiom;
import org.semanticweb.owlapi.model.OWLLiteral;
import org.semanticweb.owlapi.model.OWLObjectExactCardinality;
import org.semanticweb.owlapi.model.OWLObjectHasValue;
import org.semanticweb.owlapi.model.OWLObjectIntersectionOf;
import org.semanticweb.owlapi.model.OWLObjectMinCardinality;
import org.semanticweb.owlapi.model.OWLObjectProperty;
import org.semanticweb.owlapi.model.OWLObjectPropertyAssertionAxiom;
import org.semanticweb.owlapi.model.OWLObjectPropertyDomainAxiom;
import org.semanticweb.owlapi.model.OWLObjectPropertyExpression;
import org.semanticweb.owlapi.model.OWLObjectSomeValuesFrom;
import org.semanticweb.owlapi.model.OWLObjectUnionOf;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLSubClassOfAxiom;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The gUFO use-rules audit. {@link Gate} runs it on the asserted ontology and
 * fails the run when a checked class breaks a rule in {@code docs/gufo-use-rules.md}.
 * <p>
 * Checked classes are the named classes declared in the ontology files of the
 * run. Imports answer the particular walk. Stereotypes, quality domains, glosses,
 * and the object reason are read from those files, not copied off a superclass.
 */
public final class UseRulesAudit {

    static final String PARTICULAR = "particular";
    static final String STEREOTYPE = "stereotype";
    static final String QUALITY = "quality";
    static final String PROCESS = "process";
    static final String OBJECT_KIND = "object-kind";
    static final String POWERTYPE = "powertype";

    private static final String GUFO = "http://purl.org/nemo/gufo#";
    private static final IRI OBJECT = iri("Object");
    private static final IRI FUNCTIONAL_COMPLEX = iri("FunctionalComplex");
    private static final IRI COLLECTION = iri("Collection");
    private static final IRI QUANTITY = iri("Quantity");
    private static final IRI INTRINSIC_MODE = iri("IntrinsicMode");
    private static final IRI EXTRINSIC_MODE = iri("ExtrinsicMode");
    private static final IRI QUALITY_CLASS = iri("Quality");
    private static final IRI QUALITY_VALUE = iri("QualityValue");
    private static final IRI RELATOR = iri("Relator");
    private static final IRI EVENT = iri("Event");
    private static final IRI SITUATION = iri("Situation");
    private static final IRI ABSTRACT_INDIVIDUAL = iri("AbstractIndividual");
    private static final IRI KIND = iri("Kind");
    private static final IRI SUB_KIND = iri("SubKind");
    private static final IRI ROLE = iri("Role");
    private static final IRI PHASE = iri("Phase");
    private static final IRI CATEGORY = iri("Category");
    private static final IRI MIXIN = iri("Mixin");
    private static final IRI ROLE_MIXIN = iri("RoleMixin");
    private static final IRI PHASE_MIXIN = iri("PhaseMixin");
    private static final IRI EVENT_TYPE = iri("EventType");
    private static final IRI SITUATION_TYPE = iri("SituationType");
    private static final IRI ABSTRACT_TYPE = iri("AbstractIndividualType");
    private static final IRI TYPE = iri("Type");
    private static final IRI HAS_QUALITY_VALUE = iri("hasQualityValue");
    private static final IRI HAS_REIFIED_QUALITY_VALUE = iri("hasReifiedQualityValue");
    private static final IRI HAS_ASSOCIATED_QUALITY_VALUE_TYPE = iri("hasAssociatedQualityValueType");
    private static final IRI CONCERNS_QUALITY_TYPE = iri("concernsQualityType");
    private static final IRI CATEGORIZES = iri("categorizes");
    private static final IRI PARTITIONS = iri("partitions");
    private static final IRI RDFS_COMMENT = IRI.create("http://www.w3.org/2000/01/rdf-schema#comment");
    private static final IRI SKOS_DEFINITION = IRI.create("http://www.w3.org/2004/02/skos/core#definition");

    private static final Set<IRI> ENDURANT_STEREOTYPES = Set.of(
            KIND, SUB_KIND, ROLE, PHASE, CATEGORY, MIXIN, ROLE_MIXIN, PHASE_MIXIN);
    private static final Set<IRI> NON_SORTALS = Set.of(CATEGORY, MIXIN, ROLE_MIXIN, PHASE_MIXIN);
    private static final Set<IRI> STEREOTYPES = new HashSet<>();
    private static final Set<String> SKIP_NAMESPACES = Set.of(
            GUFO,
            "http://www.w3.org/2002/07/owl#",
            "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
            "http://www.w3.org/2000/01/rdf-schema#",
            "http://www.w3.org/2001/XMLSchema#",
            "http://www.w3.org/2004/02/skos/core#",
            "http://purl.org/dc/terms/",
            "http://purl.org/dc/elements/1.1/");

    static {
        STEREOTYPES.addAll(ENDURANT_STEREOTYPES);
        STEREOTYPES.add(EVENT_TYPE);
        STEREOTYPES.add(SITUATION_TYPE);
        STEREOTYPES.add(ABSTRACT_TYPE);
        STEREOTYPES.add(TYPE);
    }

    private enum Particular {
        OBJECT("object"),
        MODE("mode"),
        EXTRINSIC_MODE("extrinsic mode"),
        QUALITY("quality"),
        RELATOR("relator"),
        EVENT("event"),
        SITUATION("situation"),
        ABSTRACT("abstract");

        private final String label;

        Particular(String label) {
            this.label = label;
        }

        String label() {
            return label;
        }
    }

    private static final Set<Particular> ENDURANTS = Set.of(
            Particular.OBJECT, Particular.MODE, Particular.EXTRINSIC_MODE, Particular.QUALITY, Particular.RELATOR);

    private UseRulesAudit() {}

    /**
     * Violations in the asserted axioms of {@code ontology}, which includes every
     * file the gate unioned and excludes imported support ontologies.
     */
    public static List<String> check(OWLOntology ontology) {
        Map<IRI, Set<IRI>> supers = superclassGraph(ontology, true);
        Map<IRI, Set<IRI>> requiredSupers = superclassGraph(ontology, false);
        Map<IRI, Set<IRI>> dataSupers = dataSuperGraph(ontology);
        Map<IRI, Set<IRI>> objectSupers = objectSuperGraph(ontology);
        Set<IRI> declared = declaredClasses(ontology);
        Set<IRI> powertypeSubjects = powertypeSubjects(ontology, objectSupers);
        var hits = new TreeSet<Hit>();
        for (IRI iri : declared) {
            Set<IRI> stereotypes = stereotypesOf(ontology, iri);
            Set<Particular> viaSupers = particulars(iri, supers);
            Set<Particular> parts = viaSupers;
            if (parts.isEmpty() && intersects(stereotypes, NON_SORTALS)) {
                parts = particularsOfSubclasses(ontology, iri, supers);
            }
            checkParticularAndStereotype(iri, parts, stereotypes, hits);
            checkPowertype(iri, stereotypes, powertypeSubjects, requiredSupers, hits);
            if (viaSupers.contains(Particular.QUALITY)
                    && !usesQualityValue(iri, supers, requiredSupers, dataSupers, objectSupers, ontology)) {
                hits.add(new Hit(iri, QUALITY, "does not use gufo:hasQualityValue"));
            }
            if (processGloss(ontology, iri) && !isEvent(viaSupers, stereotypes)) {
                hits.add(new Hit(iri, PROCESS, "gloss is a process but the class is not an event"));
            }
            if (kindOfObjectWithoutReason(ontology, iri, stereotypes)) {
                hits.add(new Hit(iri, OBJECT_KIND,
                        "is a Kind of gufo:Object without a comment that no finer gUFO class applies"));
            }
        }
        for (IRI iri : powertypeSubjects) {
            if (!declared.contains(iri)) {
                checkPowertype(iri, stereotypesOf(ontology, iri), powertypeSubjects, requiredSupers, hits);
            }
        }
        return hits.stream().map(Hit::format).toList();
    }

    private static void checkParticularAndStereotype(
            IRI iri, Set<Particular> parts, Set<IRI> stereotypes, Set<Hit> hits) {
        boolean plainType = stereotypes.contains(TYPE) && !intersects(stereotypes, otherThanType());
        if (parts.isEmpty()) {
            if (!plainType) {
                hits.add(new Hit(iri, PARTICULAR, "does not name a particular"));
            }
        } else if (parts.size() > 1 && !(ENDURANTS.containsAll(parts) && intersects(stereotypes, NON_SORTALS))) {
            hits.add(new Hit(iri, PARTICULAR, "names more than one particular: " + names(parts)));
        }
        Set<IRI> asserted = new TreeSet<>(Comparator.comparing(IRI::toString));
        for (IRI stereotype : stereotypes) {
            if (STEREOTYPES.contains(stereotype)) {
                asserted.add(stereotype);
            }
        }
        if (asserted.isEmpty()) {
            hits.add(new Hit(iri, STEREOTYPE, "does not assert a gUFO stereotype"));
        } else if (!parts.isEmpty() && !stereotypeMatches(parts, asserted)) {
            hits.add(new Hit(iri, STEREOTYPE,
                    "stereotype " + localNames(asserted) + " does not match particular " + names(parts)));
        }
    }

    private static void checkPowertype(
            IRI iri,
            Set<IRI> stereotypes,
            Set<IRI> powertypeSubjects,
            Map<IRI, Set<IRI>> requiredSupers,
            Set<Hit> hits) {
        boolean plainType = stereotypes.contains(TYPE) && !intersects(stereotypes, otherThanType());
        boolean categorizesOrPartitions = powertypeSubjects.contains(iri);
        if ((plainType || categorizesOrPartitions) && !reaches(iri, TYPE, requiredSupers)) {
            hits.add(new Hit(iri, POWERTYPE,
                    "is a powertype (gufo:Type) without rdfs:subClassOf gufo:Type (e.g. gufo:EndurantType)"));
        }
    }

    private static Set<IRI> powertypeSubjects(OWLOntology ontology, Map<IRI, Set<IRI>> objectSupers) {
        var subjects = new TreeSet<IRI>(Comparator.comparing(IRI::toString));
        for (OWLObjectPropertyAssertionAxiom ax : ontology.getAxioms(AxiomType.OBJECT_PROPERTY_ASSERTION)) {
            if (!ax.getSubject().isNamed()) {
                continue;
            }
            IRI prop = propertyIri(ax.getProperty());
            if (prop != null && (reaches(prop, CATEGORIZES, objectSupers) || reaches(prop, PARTITIONS, objectSupers))) {
                IRI subject = ax.getSubject().asOWLNamedIndividual().getIRI();
                if (inScope(subject)) {
                    subjects.add(subject);
                }
            }
        }
        return subjects;
    }

    private static boolean stereotypeMatches(Set<Particular> parts, Set<IRI> stereotypes) {
        if (parts.equals(Set.of(Particular.EVENT))) {
            return stereotypes.contains(EVENT_TYPE);
        }
        if (parts.equals(Set.of(Particular.SITUATION))) {
            return stereotypes.contains(SITUATION_TYPE);
        }
        if (parts.equals(Set.of(Particular.ABSTRACT))) {
            return stereotypes.contains(ABSTRACT_TYPE);
        }
        if (ENDURANTS.containsAll(parts)) {
            if (parts.size() > 1) {
                return intersects(stereotypes, NON_SORTALS);
            }
            return intersects(stereotypes, ENDURANT_STEREOTYPES);
        }
        return false;
    }

    private static boolean isEvent(Set<Particular> viaSupers, Set<IRI> stereotypes) {
        return viaSupers.equals(Set.of(Particular.EVENT)) && stereotypes.contains(EVENT_TYPE);
    }

    private static boolean kindOfObjectWithoutReason(OWLOntology ontology, IRI iri, Set<IRI> stereotypes) {
        if (!stereotypes.contains(KIND)) {
            return false;
        }
        boolean directObject = false;
        boolean directFiner = false;
        OWLClass cls = ontology.getOWLOntologyManager().getOWLDataFactory().getOWLClass(iri);
        for (OWLSubClassOfAxiom ax : ontology.getSubClassAxiomsForSubClass(cls)) {
            if (!ax.getSuperClass().isOWLClass()) {
                continue;
            }
            IRI parent = ax.getSuperClass().asOWLClass().getIRI();
            if (OBJECT.equals(parent)) {
                directObject = true;
            }
            if (FUNCTIONAL_COMPLEX.equals(parent) || COLLECTION.equals(parent) || QUANTITY.equals(parent)) {
                directFiner = true;
            }
        }
        if (!directObject || directFiner) {
            return false;
        }
        for (String comment : annotations(ontology, iri, RDFS_COMMENT)) {
            if (comment.toLowerCase(Locale.ROOT).contains("no finer gufo class")) {
                return false;
            }
        }
        return true;
    }

    private static boolean processGloss(OWLOntology ontology, IRI iri) {
        for (String text : glosses(ontology, iri)) {
            if (isProcessGloss(text)) {
                return true;
            }
        }
        return false;
    }

    static boolean isProcessGloss(String text) {
        String normalized = text.replaceAll("\\s+", " ").trim();
        for (String sentence : normalized.split("(?<=[.!?])\\s+")) {
            String s = sentence.trim();
            if (s.matches("(?i)^(?:a|an)\\s+process\\b.*")) {
                return true;
            }
            if (s.matches("(?i)^(?:a|an)\\s+event\\s+(?:that|in\\s+which|of)\\b.*")) {
                return true;
            }
            if (s.matches("(?i)^(?:a|an)\\s+happening\\b.*")) {
                return true;
            }
            if (s.matches("(?i)^(?:a|an)\\s+run\\s+of\\b.*")) {
                return true;
            }
        }
        return false;
    }

    private static boolean usesQualityValue(
            IRI quality,
            Map<IRI, Set<IRI>> supers,
            Map<IRI, Set<IRI>> requiredSupers,
            Map<IRI, Set<IRI>> dataSupers,
            Map<IRI, Set<IRI>> objectSupers,
            OWLOntology ontology) {
        for (OWLOntology ont : ontology.getImportsClosure()) {
            for (OWLDataPropertyDomainAxiom ax : ont.getAxioms(AxiomType.DATA_PROPERTY_DOMAIN)) {
                if (domainGivesValue(quality, propertyIri(ax.getProperty()), HAS_QUALITY_VALUE, dataSupers, ax.getDomain(), supers)) {
                    return true;
                }
            }
            for (OWLObjectPropertyDomainAxiom ax : ont.getAxioms(AxiomType.OBJECT_PROPERTY_DOMAIN)) {
                if (domainGivesValue(quality, propertyIri(ax.getProperty()), HAS_REIFIED_QUALITY_VALUE, objectSupers, ax.getDomain(), supers)) {
                    return true;
                }
            }
            for (OWLSubClassOfAxiom ax : ont.getAxioms(AxiomType.SUBCLASS_OF)) {
                if (ax.getSubClass().isOWLClass()) {
                    IRI bearer = ax.getSubClass().asOWLClass().getIRI();
                    if (reaches(quality, bearer, supers) && reaches(bearer, QUALITY_CLASS, supers)
                            && restrictionGivesValue(ax.getSuperClass(), dataSupers, objectSupers)) {
                        return true;
                    }
                }
                if (restrictionConcernsQualityType(ax.getSuperClass(), quality, supers, objectSupers)) {
                    return true;
                }
            }
            for (OWLEquivalentClassesAxiom ax : ont.getAxioms(AxiomType.EQUIVALENT_CLASSES)) {
                var expressions = new ArrayList<>(ax.getClassExpressions());
                for (OWLClassExpression expr : expressions) {
                    if (restrictionConcernsQualityType(expr, quality, supers, objectSupers)) {
                        return true;
                    }
                    if (expr.isOWLClass()) {
                        IRI bearer = expr.asOWLClass().getIRI();
                        if (reaches(quality, bearer, supers) && reaches(bearer, QUALITY_CLASS, supers)) {
                            for (OWLClassExpression other : expressions) {
                                if (other != expr && restrictionGivesValue(other, dataSupers, objectSupers)) {
                                    return true;
                                }
                            }
                        }
                    }
                }
            }
            for (OWLObjectPropertyAssertionAxiom ax : ont.getAxioms(AxiomType.OBJECT_PROPERTY_ASSERTION)) {
                IRI prop = propertyIri(ax.getProperty());
                if (prop == null) {
                    continue;
                }
                if (reaches(prop, HAS_ASSOCIATED_QUALITY_VALUE_TYPE, objectSupers)
                        && ax.getSubject().isNamed()
                        && ax.getObject().isNamed()) {
                    IRI bearer = ax.getSubject().asOWLNamedIndividual().getIRI();
                    IRI valueType = ax.getObject().asOWLNamedIndividual().getIRI();
                    if (reaches(quality, bearer, supers)
                            && reaches(bearer, QUALITY_CLASS, supers)
                            && reaches(valueType, QUALITY_VALUE, requiredSupers)) {
                        return true;
                    }
                }
                if (reaches(prop, CONCERNS_QUALITY_TYPE, objectSupers)
                        && ax.getObject().isNamed()) {
                    IRI bearer = ax.getObject().asOWLNamedIndividual().getIRI();
                    if (reaches(quality, bearer, supers) && reaches(bearer, QUALITY_CLASS, supers)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean restrictionConcernsQualityType(
            OWLClassExpression expr, IRI quality, Map<IRI, Set<IRI>> supers, Map<IRI, Set<IRI>> objectSupers) {
        if (expr instanceof OWLObjectIntersectionOf and) {
            for (OWLClassExpression op : and.getOperands()) {
                if (restrictionConcernsQualityType(op, quality, supers, objectSupers)) {
                    return true;
                }
            }
            return false;
        }
        if (expr instanceof OWLObjectHasValue r && r.getFiller().isNamed()) {
            IRI prop = propertyIri(r.getProperty());
            IRI bearer = r.getFiller().asOWLNamedIndividual().getIRI();
            return prop != null
                    && reaches(prop, CONCERNS_QUALITY_TYPE, objectSupers)
                    && reaches(quality, bearer, supers)
                    && reaches(bearer, QUALITY_CLASS, supers);
        }
        return false;
    }

    private static boolean domainGivesValue(
            IRI quality, IRI property, IRI ancestor, Map<IRI, Set<IRI>> superProps,
            OWLClassExpression domain, Map<IRI, Set<IRI>> supers) {
        if (property == null || !reaches(property, ancestor, superProps)) {
            return false;
        }
        for (IRI named : namedClasses(domain)) {
            if (reaches(quality, named, supers) && reaches(named, QUALITY_CLASS, supers)) {
                return true;
            }
        }
        return false;
    }

    private static boolean restrictionGivesValue(
            OWLClassExpression expr, Map<IRI, Set<IRI>> dataSupers, Map<IRI, Set<IRI>> objectSupers) {
        if (expr instanceof OWLObjectIntersectionOf and) {
            for (OWLClassExpression op : and.getOperands()) {
                if (restrictionGivesValue(op, dataSupers, objectSupers)) {
                    return true;
                }
            }
            return false;
        }
        if (expr instanceof OWLDataSomeValuesFrom r) {
            return dataRestrictionUses(r.getProperty(), dataSupers);
        }
        if (expr instanceof OWLDataMinCardinality r) {
            return r.getCardinality() >= 1 && dataRestrictionUses(r.getProperty(), dataSupers);
        }
        if (expr instanceof OWLDataExactCardinality r) {
            return r.getCardinality() >= 1 && dataRestrictionUses(r.getProperty(), dataSupers);
        }
        if (expr instanceof OWLDataAllValuesFrom) {
            return false;
        }
        if (expr instanceof OWLObjectSomeValuesFrom r) {
            return objectRestrictionUses(r.getProperty(), objectSupers);
        }
        if (expr instanceof OWLObjectMinCardinality r) {
            return r.getCardinality() >= 1 && objectRestrictionUses(r.getProperty(), objectSupers);
        }
        if (expr instanceof OWLObjectExactCardinality r) {
            return r.getCardinality() >= 1 && objectRestrictionUses(r.getProperty(), objectSupers);
        }
        return false;
    }

    private static boolean dataRestrictionUses(OWLDataPropertyExpression property, Map<IRI, Set<IRI>> dataSupers) {
        IRI iri = propertyIri(property);
        return iri != null && reaches(iri, HAS_QUALITY_VALUE, dataSupers);
    }

    private static boolean objectRestrictionUses(OWLObjectPropertyExpression property, Map<IRI, Set<IRI>> objectSupers) {
        IRI iri = propertyIri(property);
        return iri != null && reaches(iri, HAS_REIFIED_QUALITY_VALUE, objectSupers);
    }

    private static Set<IRI> declaredClasses(OWLOntology ontology) {
        var classes = new TreeSet<IRI>(Comparator.comparing(IRI::toString));
        ontology.getAxioms(AxiomType.DECLARATION).forEach(ax -> {
            if (ax.getEntity().isOWLClass()) {
                IRI iri = ax.getEntity().getIRI();
                if (inScope(iri)) {
                    classes.add(iri);
                }
            }
        });
        return classes;
    }

    private static boolean inScope(IRI iri) {
        String value = iri.toString();
        for (String ns : SKIP_NAMESPACES) {
            if (value.startsWith(ns)) {
                return false;
            }
        }
        return true;
    }

    private static Set<IRI> stereotypesOf(OWLOntology ontology, IRI iri) {
        var types = new HashSet<IRI>();
        var individual = ontology.getOWLOntologyManager().getOWLDataFactory().getOWLNamedIndividual(iri);
        ontology.getClassAssertionAxioms(individual).forEach(ax -> {
            if (ax.getClassExpression().isOWLClass()) {
                types.add(ax.getClassExpression().asOWLClass().getIRI());
            }
        });
        return types;
    }

    private static Set<Particular> particulars(IRI start, Map<IRI, Set<IRI>> supers) {
        var found = new HashSet<Particular>();
        var seen = new HashSet<IRI>();
        var stack = new ArrayList<IRI>();
        stack.add(start);
        while (!stack.isEmpty()) {
            IRI cur = stack.remove(stack.size() - 1);
            if (!seen.add(cur)) {
                continue;
            }
            addParticular(cur, found);
            for (IRI parent : supers.getOrDefault(cur, Set.of())) {
                stack.add(parent);
            }
        }
        return found;
    }

    private static Set<Particular> particularsOfSubclasses(
            OWLOntology ontology, IRI category, Map<IRI, Set<IRI>> supers) {
        var found = new HashSet<Particular>();
        OWLClass cls = ontology.getOWLOntologyManager().getOWLDataFactory().getOWLClass(category);
        for (OWLSubClassOfAxiom ax : ontology.getSubClassAxiomsForSuperClass(cls)) {
            if (!ax.getSubClass().isOWLClass()) {
                continue;
            }
            IRI child = ax.getSubClass().asOWLClass().getIRI();
            if (child.equals(category)) {
                continue;
            }
            found.addAll(particulars(child, supers));
        }
        return found;
    }

    private static void addParticular(IRI iri, Set<Particular> found) {
        if (OBJECT.equals(iri) || FUNCTIONAL_COMPLEX.equals(iri) || COLLECTION.equals(iri) || QUANTITY.equals(iri)) {
            found.add(Particular.OBJECT);
        } else if (INTRINSIC_MODE.equals(iri)) {
            found.add(Particular.MODE);
        } else if (EXTRINSIC_MODE.equals(iri)) {
            found.add(Particular.EXTRINSIC_MODE);
        } else if (QUALITY_CLASS.equals(iri)) {
            found.add(Particular.QUALITY);
        } else if (RELATOR.equals(iri)) {
            found.add(Particular.RELATOR);
        } else if (EVENT.equals(iri)) {
            found.add(Particular.EVENT);
        } else if (SITUATION.equals(iri)) {
            found.add(Particular.SITUATION);
        } else if (ABSTRACT_INDIVIDUAL.equals(iri)) {
            found.add(Particular.ABSTRACT);
        }
    }

    private static Map<IRI, Set<IRI>> superclassGraph(OWLOntology ontology, boolean includeUnions) {
        var supers = new HashMap<IRI, Set<IRI>>();
        for (OWLOntology ont : ontology.getImportsClosure()) {
            for (OWLSubClassOfAxiom ax : ont.getAxioms(AxiomType.SUBCLASS_OF)) {
                if (!ax.getSubClass().isOWLClass()) {
                    continue;
                }
                addAll(supers, ax.getSubClass().asOWLClass().getIRI(), namedClasses(ax.getSuperClass(), includeUnions));
            }
            ont.getAxioms(AxiomType.EQUIVALENT_CLASSES).forEach(ax -> {
                var expressions = new ArrayList<>(ax.getClassExpressions());
                for (OWLClassExpression expr : expressions) {
                    if (!expr.isOWLClass()) {
                        continue;
                    }
                    IRI sub = expr.asOWLClass().getIRI();
                    for (OWLClassExpression other : expressions) {
                        if (other == expr) {
                            continue;
                        }
                        addAll(supers, sub, namedClasses(other, includeUnions));
                    }
                }
            });
        }
        return supers;
    }

    private static Map<IRI, Set<IRI>> dataSuperGraph(OWLOntology ontology) {
        var supers = new HashMap<IRI, Set<IRI>>();
        for (OWLOntology ont : ontology.getImportsClosure()) {
            ont.getAxioms(AxiomType.SUB_DATA_PROPERTY).forEach(ax -> {
                IRI sub = propertyIri(ax.getSubProperty());
                IRI sup = propertyIri(ax.getSuperProperty());
                if (sub != null && sup != null) {
                    supers.computeIfAbsent(sub, k -> new HashSet<>()).add(sup);
                }
            });
        }
        return supers;
    }

    private static Map<IRI, Set<IRI>> objectSuperGraph(OWLOntology ontology) {
        var supers = new HashMap<IRI, Set<IRI>>();
        for (OWLOntology ont : ontology.getImportsClosure()) {
            ont.getAxioms(AxiomType.SUB_OBJECT_PROPERTY).forEach(ax -> {
                IRI sub = propertyIri(ax.getSubProperty());
                IRI sup = propertyIri(ax.getSuperProperty());
                if (sub != null && sup != null) {
                    supers.computeIfAbsent(sub, k -> new HashSet<>()).add(sup);
                }
            });
        }
        return supers;
    }

    private static Set<IRI> namedClasses(OWLClassExpression expr) {
        return namedClasses(expr, true);
    }

    private static Set<IRI> namedClasses(OWLClassExpression expr, boolean includeUnions) {
        var names = new HashSet<IRI>();
        collectNamed(expr, includeUnions, names);
        return names;
    }

    private static void collectNamed(OWLClassExpression expr, boolean includeUnions, Set<IRI> names) {
        if (expr.isOWLClass()) {
            names.add(expr.asOWLClass().getIRI());
            return;
        }
        if (expr instanceof OWLObjectIntersectionOf and) {
            for (OWLClassExpression op : and.getOperands()) {
                collectNamed(op, includeUnions, names);
            }
            return;
        }
        if (includeUnions && expr instanceof OWLObjectUnionOf or) {
            for (OWLClassExpression op : or.getOperands()) {
                collectNamed(op, true, names);
            }
        }
    }

    private static List<String> glosses(OWLOntology ontology, IRI iri) {
        var texts = new ArrayList<String>();
        texts.addAll(annotations(ontology, iri, RDFS_COMMENT));
        texts.addAll(annotations(ontology, iri, SKOS_DEFINITION));
        return texts;
    }

    private static List<String> annotations(OWLOntology ontology, IRI iri, IRI property) {
        var texts = new ArrayList<String>();
        for (OWLAnnotationAssertionAxiom ax : ontology.getAnnotationAssertionAxioms(iri)) {
            if (property.equals(ax.getProperty().getIRI()) && ax.getValue() instanceof OWLLiteral lit) {
                texts.add(lit.getLiteral());
            }
        }
        return texts;
    }

    private static boolean reaches(IRI start, IRI target, Map<IRI, Set<IRI>> edges) {
        if (start.equals(target)) {
            return true;
        }
        var seen = new HashSet<IRI>();
        var stack = new ArrayList<IRI>();
        stack.add(start);
        while (!stack.isEmpty()) {
            IRI cur = stack.remove(stack.size() - 1);
            if (!seen.add(cur)) {
                continue;
            }
            if (cur.equals(target)) {
                return true;
            }
            for (IRI next : edges.getOrDefault(cur, Set.of())) {
                stack.add(next);
            }
        }
        return false;
    }

    private static void addAll(Map<IRI, Set<IRI>> graph, IRI sub, Set<IRI> parents) {
        if (parents.isEmpty()) {
            return;
        }
        graph.computeIfAbsent(sub, k -> new HashSet<>()).addAll(parents);
    }

    private static IRI propertyIri(OWLDataPropertyExpression property) {
        if (property instanceof OWLDataProperty named) {
            return named.getIRI();
        }
        return null;
    }

    private static IRI propertyIri(OWLObjectPropertyExpression property) {
        if (property instanceof OWLObjectProperty named) {
            return named.getIRI();
        }
        return null;
    }

    private static boolean intersects(Set<IRI> left, Set<IRI> right) {
        for (IRI iri : left) {
            if (right.contains(iri)) {
                return true;
            }
        }
        return false;
    }

    private static Set<IRI> otherThanType() {
        var others = new HashSet<>(STEREOTYPES);
        others.remove(TYPE);
        return others;
    }

    private static String names(Set<Particular> parts) {
        var names = new TreeSet<String>();
        for (Particular part : parts) {
            names.add(part.label());
        }
        return String.join(", ", names);
    }

    private static String localNames(Set<IRI> iris) {
        var names = new TreeSet<String>();
        for (IRI iri : iris) {
            String value = iri.toString();
            int cut = Math.max(value.lastIndexOf('#'), value.lastIndexOf('/'));
            names.add(value.substring(cut + 1));
        }
        return String.join(", ", names);
    }

    private static IRI iri(String local) {
        return IRI.create(GUFO + local);
    }

    private record Hit(IRI iri, String rule, String detail) implements Comparable<Hit> {
        @Override
        public int compareTo(Hit other) {
            int byIri = iri.toString().compareTo(other.iri.toString());
            if (byIri != 0) {
                return byIri;
            }
            int byRule = rule.compareTo(other.rule);
            if (byRule != 0) {
                return byRule;
            }
            return detail.compareTo(other.detail);
        }

        String format() {
            return "[" + rule + "] " + iri + " " + detail;
        }
    }
}
