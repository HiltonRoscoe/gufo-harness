package com.hiltonroscoe.gufo.harness.gate;

import org.apache.jena.query.Query;
import org.apache.jena.query.QueryExecution;
import org.apache.jena.query.QueryExecutionFactory;
import org.apache.jena.query.QueryFactory;
import org.apache.jena.query.QuerySolution;
import org.apache.jena.query.QuerySolutionMap;
import org.apache.jena.query.ResultSet;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.shacl.ShaclValidator;
import org.apache.jena.shacl.Shapes;
import org.apache.jena.shacl.ValidationReport;
import org.semanticweb.HermiT.ReasonerFactory;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.formats.TurtleDocumentFormat;
import org.semanticweb.owlapi.io.StringDocumentSource;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLClass;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.profiles.OWL2DLProfile;
import org.semanticweb.owlapi.profiles.OWLProfileReport;
import org.semanticweb.owlapi.reasoner.Node;
import org.semanticweb.owlapi.reasoner.OWLReasoner;
import org.semanticweb.owlapi.reasoner.OWLReasonerFactory;
import org.semanticweb.owlapi.util.InferredOntologyGenerator;
import org.semanticweb.owlapi.util.SimpleIRIMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Validation gate for one gUFO specification ontology.
 * <p>
 * The checks, in order, are the OWL 2 DL profile, HermiT consistency and
 * coherence, SHACL on the asserted graph, the gUFO use-rules audit on the
 * asserted graph, SPARQL competency questions on the materialized graph, and
 * clause coverage when a {@link CoverageSpec} is supplied, and the reference
 * procedure (shared owner, alignment property, cited edition).
 * Turtle files are unioned. Jena does not follow {@code owl:imports}, so every
 * ontology file and every support file is read explicitly. The OWL API resolves
 * imports through the support-ontology IRI map and, unless a support ontology
 * already maps it, through {@code ontologyIri} to the first file.
 */
public final class Gate {

    private static final Comparator<String> CLAUSE_ORDER =
            Comparator.comparing(ClauseOrder::orderKey).thenComparing(Comparator.naturalOrder());

    private final String ontologyIri;
    private final List<Path> ontologyFiles;
    private final List<SupportOntology> supportOntologies;
    private final List<Path> shaclShapesFiles;
    private final List<CqSpec> competencyQuestions;
    private final CoverageSpec coverage;

    /**
     * @param ontologyIri       IRI of the ontology under test, mapped to the first file
     * @param ontologyFiles     T-box followed by any A-boxes
     * @param supportOntologies foundational ontologies, including gUFO
     * @param shaclShapesFiles  shapes, including the bundled gUFO shapes
     * @param cqSpecs           competency questions
     * @param coverage          coverage check, or null to skip it
     */
    public Gate(String ontologyIri, List<Path> ontologyFiles, List<SupportOntology> supportOntologies,
                List<Path> shaclShapesFiles, List<CqSpec> cqSpecs, CoverageSpec coverage) {
        this.ontologyIri = Namespaces.require(ontologyIri);
        if (ontologyFiles == null || ontologyFiles.isEmpty()) {
            throw new IllegalArgumentException("at least one ontology file is required");
        }
        this.ontologyFiles = List.copyOf(ontologyFiles);
        this.supportOntologies = List.copyOf(supportOntologies);
        this.shaclShapesFiles = List.copyOf(shaclShapesFiles);
        this.competencyQuestions = List.copyOf(cqSpecs);
        this.coverage = coverage;
    }

    /**
     * A gate whose only support ontology is gUFO at {@code gufoFile}.
     */
    public static Gate withGufo(String ontologyIri, List<Path> ontologyFiles, Path gufoFile,
                                List<Path> shaclShapesFiles, List<CqSpec> cqSpecs, CoverageSpec coverage) {
        return new Gate(ontologyIri, ontologyFiles,
                List.of(new SupportOntology(com.hiltonroscoe.gufo.harness.Bundled.GUFO_IRI, gufoFile)),
                shaclShapesFiles, cqSpecs, coverage);
    }

    public GateResult run() throws Exception {
        var temps = new ArrayList<Path>();
        try {
            var manager = OWLManager.createOWLOntologyManager();
            for (var sup : supportOntologies) {
                manager.getIRIMappers().add(new SimpleIRIMapper(IRI.create(sup.iri()), IRI.create(sup.file().toUri())));
            }
            for (String owner : ReferenceAudit.unsatisfiedImports(ontologyFiles, supportOntologies)) {
                Path empty = Files.createTempFile("gufo-missing-owner-", ".ttl");
                temps.add(empty);
                Files.writeString(empty, "<" + owner + "> a <http://www.w3.org/2002/07/owl#Ontology> .\n");
                manager.getIRIMappers().add(new SimpleIRIMapper(IRI.create(owner), IRI.create(empty.toUri())));
            }
            boolean baseMappedBySupport = supportOntologies.stream().anyMatch(s -> s.iri().equals(ontologyIri));
            if (!baseMappedBySupport) {
                manager.getIRIMappers().add(new SimpleIRIMapper(
                        IRI.create(ontologyIri), IRI.create(ontologyFiles.get(0).toUri())));
            }

            OWLOntology ontology = manager.loadOntologyFromOntologyDocument(ontologyFiles.get(0).toFile());
            for (int i = 1; i < ontologyFiles.size(); i++) {
                OWLOntology extra = manager.loadOntologyFromOntologyDocument(ontologyFiles.get(i).toFile());
                manager.addAxioms(ontology, extra.getAxioms());
            }

            var profileResult = checkProfile(ontology);
            var reasonerResult = checkReasoner(ontology);
            var shaclResult = runShacl();
            // Asserted graph. Entailment questions below add inferred axioms to this ontology.
            var useRulesResult = new GateResult.UseRulesResult(UseRulesAudit.check(ontology));
            var referenceResult = new GateResult.ReferenceResult(
                    ReferenceAudit.check(ontologyIri, ontologyFiles, supportOntologies));
            var cqResults = runCompetencyQuestions(manager, ontology);
            var coverageResult = coverage == null ? null : runCoverage();
            return new GateResult(profileResult, reasonerResult, shaclResult, useRulesResult, cqResults,
                    coverageResult, referenceResult);
        } finally {
            for (Path temp : temps) {
                Files.deleteIfExists(temp);
            }
        }
    }

    /**
     * Coverage only. The constructor must have been given a {@link CoverageSpec}.
     */
    public GateResult.CoverageResult runCoverageCheck() throws Exception {
        if (coverage == null) {
            throw new IllegalStateException("coverage check requires a CoverageSpec");
        }
        return runCoverage();
    }

    private GateResult.ProfileResult checkProfile(OWLOntology ontology) {
        OWLProfileReport report = new OWL2DLProfile().checkOntology(ontology);
        var violations = report.getViolations().stream().map(Object::toString).toList();
        return new GateResult.ProfileResult(violations);
    }

    private GateResult.ReasonerResult checkReasoner(OWLOntology ontology) {
        OWLReasonerFactory factory = new ReasonerFactory();
        OWLReasoner reasoner = factory.createReasoner(ontology);
        boolean consistent = reasoner.isConsistent();
        List<String> unsatisfiable = new ArrayList<>();
        if (consistent) {
            Node<OWLClass> unsatNode = reasoner.getUnsatisfiableClasses();
            unsatNode.getEntities().stream()
                    .filter(c -> !c.isOWLNothing())
                    .map(c -> c.getIRI().toString())
                    .forEach(unsatisfiable::add);
        }
        reasoner.dispose();
        return new GateResult.ReasonerResult(consistent, unsatisfiable.isEmpty(), unsatisfiable);
    }

    private GateResult.ShaclResult runShacl() {
        Model dataModel = loadJenaModel();
        Model shapesModel = ModelFactory.createDefaultModel();
        for (Path file : shaclShapesFiles) {
            shapesModel.read(file.toUri().toString());
        }
        Shapes shapes = Shapes.parse(shapesModel);
        ValidationReport report = ShaclValidator.get().validate(shapes, dataModel.getGraph());
        var violations = new ArrayList<String>();
        if (!report.conforms()) {
            report.getEntries().forEach(entry -> violations.add(entry.toString()));
        }
        return new GateResult.ShaclResult(violations);
    }

    private List<GateResult.CqResult> runCompetencyQuestions(
            OWLOntologyManager manager, OWLOntology ontology) throws Exception {
        var asserted = new ArrayList<GateResult.CqResult>();
        for (var spec : competencyQuestions) {
            if (spec.openWorldNegative()) {
                asserted.add(new GateResult.CqResult(spec.id(), spec.sparql(), spec.expectedCount(), -1));
            } else if ("inconsistency".equals(spec.form())) {
                boolean inconsistent = spec.probe() != null
                        && !spec.probe().isBlank()
                        && probeIsInconsistent(ontology, spec.probe());
                asserted.add(new GateResult.CqResult(spec.id(), spec.probe() == null ? "" : spec.probe(),
                        0, inconsistent ? 0 : 1));
            } else if ("disjoint".equals(spec.form())) {
                boolean present = assertsDisjoint(ontology, spec.left(), spec.right());
                asserted.add(new GateResult.CqResult(spec.id(), "", 1, present ? 1 : 0));
            } else {
                asserted.add(null);
            }
        }

        OWLDataFactory df = manager.getOWLDataFactory();
        OWLReasoner reasoner = new ReasonerFactory().createReasoner(ontology);
        Path materializedFile = Files.createTempFile("gufo-harness-materialized-", ".ttl");
        try {
            var generator = new InferredOntologyGenerator(reasoner);
            generator.fillOntology(df, ontology);
            manager.saveOntology(ontology, new TurtleDocumentFormat(), IRI.create(materializedFile.toUri()));
        } finally {
            reasoner.dispose();
        }

        Model model = ModelFactory.createDefaultModel();
        model.read(materializedFile.toUri().toString());
        for (var sup : supportOntologies) {
            model.read(sup.file().toUri().toString());
        }
        try {
            var results = new ArrayList<GateResult.CqResult>();
            for (int i = 0; i < competencyQuestions.size(); i++) {
                if (asserted.get(i) != null) {
                    results.add(asserted.get(i));
                    continue;
                }
                var spec = competencyQuestions.get(i);
                Query query = QueryFactory.create(spec.sparql());
                int actual;
                try (QueryExecution qexec = QueryExecutionFactory.create(query, model)) {
                    if (query.isAskType()) {
                        actual = qexec.execAsk() ? 1 : 0;
                    } else {
                        ResultSet rs = qexec.execSelect();
                        actual = 0;
                        while (rs.hasNext()) {
                            rs.next();
                            actual++;
                        }
                    }
                }
                results.add(new GateResult.CqResult(spec.id(), spec.sparql(), spec.expectedCount(), actual));
            }
            return results;
        } finally {
            Files.deleteIfExists(materializedFile);
        }
    }

    private static boolean probeIsInconsistent(OWLOntology ontology, String probeTurtle) throws Exception {
        var manager = OWLManager.createOWLOntologyManager();
        var copy = manager.createOntology();
        for (OWLOntology imported : ontology.getImportsClosure()) {
            manager.addAxioms(copy, imported.getAxioms());
        }
        var probe = manager.loadOntologyFromOntologyDocument(new StringDocumentSource(probeTurtle));
        manager.addAxioms(copy, probe.getAxioms());
        OWLReasoner reasoner = new ReasonerFactory().createReasoner(copy);
        try {
            return !reasoner.isConsistent();
        } finally {
            reasoner.dispose();
        }
    }

    private static boolean assertsDisjoint(OWLOntology ontology, String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        OWLDataFactory df = ontology.getOWLOntologyManager().getOWLDataFactory();
        OWLClass a = df.getOWLClass(IRI.create(left));
        OWLClass b = df.getOWLClass(IRI.create(right));
        return ontology.disjointClassesAxioms(a).anyMatch(axiom -> axiom.getClassExpressions().contains(b));
    }

    private GateResult.CoverageResult runCoverage() throws Exception {
        Model onto = loadJenaModel();
        Model manifest = read(coverage.manifestFile());
        Model registry = read(coverage.coverageFile());
        Model shapes = ModelFactory.createDefaultModel();
        for (Path file : shaclShapesFiles) {
            shapes.read(file.toUri().toString());
        }
        Model glossary = readIfPresent(coverage.glossaryFile());
        Model regexLayer = readIfPresent(coverage.regexFile());
        var requirements = RequirementCoverage.requirementsByClause(coverage.provisionsFile());

        boolean global = coverage.global();
        String phase = coverage.phase();
        Map<String, Leaf> leaves = new TreeMap<>(CLAUSE_ORDER);
        String leafQ = """
                SELECT ?n ?p ?nl WHERE {
                    ?c a <%s> ; <%s> ?n ; <%s> true .
                    OPTIONAL { ?c <%s> ?p }
                    OPTIONAL { ?c <%s> ?nl }
                }
                """.formatted(
                coverage.term("Clause"),
                coverage.term("clauseNumber"),
                coverage.term("isLeaf"),
                coverage.term("owningPhase"),
                coverage.term("numericLimit"));
        try (QueryExecution ex = QueryExecutionFactory.create(QueryFactory.create(leafQ), manifest)) {
            ResultSet rs = ex.execSelect();
            while (rs.hasNext()) {
                QuerySolution s = rs.next();
                String n = s.getLiteral("n").getString();
                String p = s.contains("p") ? s.getLiteral("p").getString() : "";
                boolean nl = s.contains("nl") && s.getLiteral("nl").getBoolean();
                leaves.put(n, new Leaf(n, p, nl));
            }
        }

        Map<String, RegEntry> regs = new TreeMap<>(CLAUSE_ORDER);
        List<String> invalid = new ArrayList<>();
        String regQ = """
                SELECT ?cov ?n ?st WHERE {
                    ?cov a <%s> ; <%s> ?n ; <%s> ?st .
                }
                """.formatted(
                coverage.term("ClauseCoverage"),
                coverage.term("clauseNumber"),
                coverage.term("status"));
        try (QueryExecution ex = QueryExecutionFactory.create(QueryFactory.create(regQ), registry)) {
            ResultSet rs = ex.execSelect();
            while (rs.hasNext()) {
                QuerySolution s = rs.next();
                String n = s.getLiteral("n").getString();
                if (regs.containsKey(n)) {
                    invalid.add(n + " (duplicate registry entry)");
                    continue;
                }
                String st = s.getLiteral("st").getString();
                Resource cov = s.getResource("cov");
                regs.put(n, new RegEntry(
                        st,
                        iris(registry, cov, coverage.term("addressedBy")),
                        iris(registry, cov, coverage.term("shaclValidatedBy")),
                        iris(registry, cov, coverage.term("termEncodedBy")),
                        iris(registry, cov, coverage.term("regexEncodedBy")),
                        literals(registry, cov, coverage.term("nonAxiomatizationRationale"))));
            }
        }

        List<String> expected = new ArrayList<>();
        for (var entry : leaves.entrySet()) {
            if (global || entry.getValue().phase.equals(phase)) {
                expected.add(entry.getKey());
            }
        }

        List<String> missing = new ArrayList<>();
        Set<String> leafSet = leaves.keySet();
        for (String n : expected) {
            RegEntry re = regs.get(n);
            if (re == null) {
                missing.add(n);
                continue;
            }
            switch (re.status) {
                case "encoded" -> {
                    if (global && !contains(onto, re.addressedBy)) {
                        invalid.add(n + " (encoded; addressedBy unresolved)");
                    }
                }
                case "shacl-encoded" -> {
                    if (!contains(shapes, re.shaclValidatedBy)) {
                        invalid.add(n + " (shacl-encoded; shaclValidatedBy unresolved)");
                    }
                }
                case "term-encoded" -> {
                    if (coverage.glossaryFile() == null) {
                        invalid.add(n + " (term-encoded; glossary not loaded)");
                    } else if (global && !contains(glossary, re.termEncodedBy)) {
                        invalid.add(n + " (term-encoded; termEncodedBy unresolved)");
                    }
                }
                case "regex-encoded" -> {
                    if (coverage.regexFile() == null) {
                        invalid.add(n + " (regex-encoded; regex layer not loaded)");
                    } else if (global && !contains(regexLayer, re.regexEncodedBy)) {
                        invalid.add(n + " (regex-encoded; regexEncodedBy unresolved)");
                    }
                }
                case "not-applicable" -> {
                    if (!leaves.get(n).numericLimit) {
                        invalid.add(n + " (not-applicable but not numericLimit)");
                    }
                }
                case "recorded" -> {
                    boolean rationale = re.rationales.stream().anyMatch(r -> !r.isBlank());
                    if (!rationale) {
                        invalid.add(n + " (recorded; rationale missing)");
                    } else if (RequirementCoverage.boilerplateOnRequirement(n, re.rationales, requirements)) {
                        invalid.add(n + " (recorded; requirement closed by a boilerplate rationale)");
                    }
                }
                default -> invalid.add(n + " (unknown status: " + re.status + ")");
            }
        }

        List<String> fabricated = new ArrayList<>();
        for (String n : regs.keySet()) {
            if (!leafSet.contains(n)) {
                fabricated.add(n);
            }
        }
        return new GateResult.CoverageResult(
                List.copyOf(expected), List.copyOf(missing), List.copyOf(invalid), List.copyOf(fabricated));
    }

    private static Set<String> iris(Model model, Resource cov, String predicate) {
        Set<String> found = new TreeSet<>();
        QuerySolutionMap init = new QuerySolutionMap();
        init.add("cov", cov);
        String query = "SELECT ?a WHERE { ?cov <%s> ?a }".formatted(predicate);
        try (QueryExecution ex = QueryExecutionFactory.create(QueryFactory.create(query), model, init)) {
            ResultSet rs = ex.execSelect();
            while (rs.hasNext()) {
                RDFNode node = rs.next().get("a");
                if (node != null && node.isURIResource()) {
                    found.add(node.asResource().getURI());
                }
            }
        }
        return found;
    }

    private static List<String> literals(Model model, Resource cov, String predicate) {
        List<String> found = new ArrayList<>();
        QuerySolutionMap init = new QuerySolutionMap();
        init.add("cov", cov);
        String query = "SELECT ?a WHERE { ?cov <%s> ?a }".formatted(predicate);
        try (QueryExecution ex = QueryExecutionFactory.create(QueryFactory.create(query), model, init)) {
            ResultSet rs = ex.execSelect();
            while (rs.hasNext()) {
                RDFNode node = rs.next().get("a");
                if (node != null && node.isLiteral()) {
                    found.add(node.asLiteral().getString());
                }
            }
        }
        return found;
    }

    private static boolean contains(Model model, Set<String> iris) {
        for (String iri : iris) {
            if (model.containsResource(model.createResource(iri))) {
                return true;
            }
        }
        return false;
    }

    private static Model read(Path file) {
        Model model = ModelFactory.createDefaultModel();
        model.read(file.toUri().toString());
        return model;
    }

    private static Model readIfPresent(Path file) {
        Model model = ModelFactory.createDefaultModel();
        if (file != null && Files.isRegularFile(file)) {
            model.read(file.toUri().toString());
        }
        return model;
    }

    private Model loadJenaModel() {
        Model model = ModelFactory.createDefaultModel();
        for (Path file : ontologyFiles) {
            model.read(file.toUri().toString());
        }
        for (var sup : supportOntologies) {
            model.read(sup.file().toUri().toString());
        }
        return model;
    }

    private record Leaf(String number, String phase, boolean numericLimit) {}

    private record RegEntry(
            String status,
            Set<String> addressedBy,
            Set<String> shaclValidatedBy,
            Set<String> termEncodedBy,
            Set<String> regexEncodedBy,
            List<String> rationales
    ) {}
}
