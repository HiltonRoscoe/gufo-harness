# gUFO use rules

These rules are the readings the `gufo-*` ontologies implement. A row matches an axiom a gate has accepted. gUFO is version 1.0.0, IRI `http://purl.org/nemo/gufo#`. The shared publication ontology is `https://hiltonroscoe.com/ns/gufo/markup#`, prefix `markup`.

## How to read a gUFO class

An individual is a particular. The class that classifies it also carries a stereotype, written as `rdf:type` of the class IRI.

Ask two questions, in this order.

1. What sort of particular is an instance? Object, intrinsic mode, quality, relator, event, situation, or abstract individual.
2. Which stereotype classifies that type? Kind, SubKind, Role, Phase, EventType, SituationType, or AbstractIndividualType. A class that spans more than one Kind uses Category, Mixin, RoleMixin, or PhaseMixin.

### The particular

An object is a concrete endurant with its own identity. gUFO offers three object sorts: functional complex, collection, and quantity. A document and an element are functional complexes.

An intrinsic mode inheres in one concrete bearer. An attribute inheres in an element. A DSSSL characteristic inheres in a flow object. `gufo:inheresIn` is functional: one bearer.

A quality is a measurable aspect and inheres in one concrete individual. A mode is a concrete individual, so the scalar value is a quality that inheres in the mode. A value that is another object stays an object property. It does not become a quality.

A relator is the relationship. It `gufo:mediates` at least two endurants. The things it connects remain objects. Two functional subproperties of `gufo:mediates` can supply the two ends when they point at distinct endurants. A minimum cardinality of two on one subproperty does the same job when the ends are of one class.

An event is a happening. A situation is a state of affairs that obtains. An abstract individual is the rule-set, the constraint, or another non-concrete particular. `gufo:AbstractIndividual` is disjoint from `gufo:ConcreteIndividual`. An object is concrete, so an abstract individual is not an object.

### The stereotype

A Kind supplies the identity principle. An individual has one Kind.

A SubKind is a rigid narrowing of a Kind, or of another SubKind. Membership is settled by what the individual is. Profiles may nest or overlap. A class that rejects a parent rule is a different class, and it is not a SubKind of that parent. A SubKind does not force every individual of the parent into the narrower class.

A Phase is temporary and intrinsic. A Role is temporary and relational: the same individual bears it in some situations and not in others. A rigid class does not specialize a Role or a Phase. Give the Role the Kind, or a SubKind of that Kind, as its direct superclass.

EventType, SituationType, and AbstractIndividualType are the stereotypes for events, situations, and abstract individuals. Assert the stereotype on the class. Subclassing `gufo:Event`, `gufo:Situation`, or `gufo:AbstractIndividual` leaves the stereotype unasserted.

Stereotypes are punning assertions. They travel with the class IRI, and they do not travel along `rdfs:subClassOf`. `owl:equivalentClass` does not transfer the punned type either. Every subclass asserts its own stereotype.

A powertype is a plain `gufo:Type`. It is the subject of `gufo:categorizes`. The domain of `gufo:categorizes` excludes `gufo:ConcreteIndividualType`, so the powertype is not also a Kind or a Category. Each specific type asserts both punning facets: it is an instance of the powertype, and it subclasses the base. When the base is a Kind, the specific type is also a SubKind. HermiT does not infer one facet from the other. `sgml:ElementType` categorizes `sgml:Element`. The same pattern is `sgml:DocumentType`, `grove:NodeClass`, `hytime:DataAttributeForm`, and `dsssl:FlowObjectClass`.

A Category or a RoleMixin classifies individuals of more than one Kind. `xpath:Node` is a Category over `xpath:TreeNode` (a functional complex) and `xpath:QualifierNode` (an intrinsic mode). `grove:GroveSource` is a RoleMixin.

### What the gate checks

The gUFO shapes look at the asserted graph. They forbid a Kind or SubKind from subclassing a Role or a Phase. They require a SubKind, Phase, or Role to name at least one asserted sortal parent. They do not require a positive Endurant, Event, or Situation anchor, and they do not require EventType, SituationType, or SubKind on every subclass. A green gate does not prove a stereotype was asserted.

`scripts/stereotype-audit.mjs` is a text scan of Turtle. It lists named classes that subclass an event without EventType, a situation without SituationType, or a Kind without a stereotype. It does not see classes that subclass none of those, which is why the plain SGML syntax containers stay out of its report. Confirm each line before adding a stereotype. Run it from this repository:

```powershell
node scripts/stereotype-audit.mjs ..\gufo-sgml\ontology
```

Pass more ontology directories as further arguments. The script skips `coverage`, `glossary`, and `clauses` files.

## Family table

Each row is a concept the ontologies already share. The example is one IRI that a gate loads.

| Concept | Stereotype | Shared class | Example |
|---|---|---|---|
| Formal language | AbstractIndividualType | `markup:FormalLanguage` | `xpath:xpath10Language` |
| Normative publication | Kind of `gufo:Object` | `markup:NormativePublication` | `markup:iso8879` |
| Referenced and host roles | Role, direct subclass of the publication Kind | `markup:ReferencedPublication`, `markup:HostSpecification` | `xpath:xsltHost` |
| Constraint | AbstractIndividualType | `markup:Constraint` | `markup:sampleConstraint` |
| Violation | SituationType | `markup:Violation` | `markup:sampleViolation` |
| Error | SituationType under `markup:Violation` | `markup:Violation` | `xml1:Error` |
| Document profile | SubKind | none | `sgml:BasicSGMLDocument` |
| Conformance | Role of the document Kind | none | `xml1:ValidDocument` |
| Processor and parser | Kind for the program; Role whose direct superclass is that Kind | none | `sgml:ValidatingSGMLParser` |
| Attribute and characteristic | Kind of `gufo:IntrinsicMode` | none | `sgml:Attribute` |
| Value quality | Kind of `gufo:Quality` inhering in the mode | none | `sgml:AttributeValue` |
| Association | Kind of `gufo:Relator` | none | `sgml:IDREFLink` |
| Component | subproperty of `gufo:isComponentOf`; the part is the subject | `gufo:isComponentOf` | `sgml:parserComponentOf` |
| Collection member | subproperty of `gufo:isCollectionMemberOf`; the member is the subject | `gufo:isCollectionMemberOf` | `grove:isMemberOfHypergrove` |
| Participant | `gufo:participatedIn`; the participant is the subject | `gufo:participatedIn` | `sgml:exampleParse` |

Notes that keep the rows honest:

- A publication defines a formal language (`markup:defines`). `xpath:XPathLanguage`, `hytime:HyTimeLanguage`, and `dsssl:DssslLanguage` subclass `markup:FormalLanguage`. The rule-set stays an abstract individual. A social artifact that bears a language is a separate individual, and these ontologies do not declare one.
- The publication SubKinds are `markup:InternationalStandard`, `markup:Recommendation`, `markup:TechnicalCorrigendum`, and `markup:Erratum`. They are pairwise disjoint. `markup:xml10FifthEdition` is a Recommendation. `sgml:iso8879`, `dsssl:iso8879`, `hytime:iso8879`, and `xml1:refISO8879` are `owl:sameAs` `markup:iso8879`. One publication, two IRIs. A query that counts cited standards filters to the specification namespace, or it explains the extra node.
- `sgml:ReferencedStandard`, `dsssl:ReferencedStandard`, and `hytime:ReferencedStandard` are each `owl:equivalentClass` `markup:ReferencedPublication`. `dsssl:ReferencedStandard` asserts that role as its superclass. `sgml:ReferencedStandard` and `hytime:ReferencedStandard` assert `markup:NormativePublication`. `xmlns:NormativeReference` and `xmlns:NonNormativeReference` assert the publication Kind and are disjoint from each other. `xpath:HostSpecification` is `owl:equivalentClass` `markup:HostSpecification`. `sgml:NormativeSocialObject` is `owl:equivalentClass` `markup:NormativePublication` and is not itself declared a Kind.
- Constraint classes include `xml1:ValidityConstraint`, `hytime:DocumentationConstraint`, `hytime:LexicalConstraint`, and `xmlns:NamespaceConstraint`. Applying the rule yields a situation. Error classes include `xpath:EvaluationError`, `sgml:ReportableMarkupError`, and `sgml:FormalPublicIdentifierError`.
- `sgml:MinimalSGMLDocument` and `sgml:VariantConformingSGMLDocument` are SubKinds of `sgml:SGMLDocument`, pairwise disjoint from `sgml:BasicSGMLDocument` and from each other. Their union is not every SGML document. `sgml:syntaxOnlyBasicDoc` is a basic document and is not inferred to be the conformance Role. An XML document is not a SubKind of an SGML document. Schema-relative validity is the Role `xml1:ValidDocument`. `xml1:noDtdDoc` is an XML document and is not inferred to be valid. `xml1:Conformance` remains the situation, distinct from that Role.
- The program Kind is `sgml:SGMLParser`, `xml1:XMLProcessor`, `dsssl:DssslSystem`, or `hytime:HyTimeEngine`. `sgml:ConformingSGMLParser` and `sgml:ValidatingSGMLParser` are both Roles of `sgml:SGMLParser`. `xml1:ValidatingProcessor` and `xml1:NonValidatingProcessor` are disjoint Roles of `xml1:XMLProcessor`, with no covering union. `xmlns:NamespaceValidatingProcessor` stays a SubKind of `xmlns:NamespaceAwareProcessor`. `hytime:ValidatingHyTimeEngine` stays a SubKind of `hytime:HyTimeEngine`. A rigid class keeps a Kind or SubKind as its parent.
- Attribute and characteristic classes stay in the specification ontology: `sgml:Attribute`, `xml1:Attribute`, `hytime:DataAttribute`, `dsssl:Characteristic`, and `xpath:QualifierNode`. `dsssl:Characteristic` is disjoint from `sgml:Attribute`. Named characteristic classes are SubKinds of the mode. There is one quality class for DSSSL values, `dsssl:CharacteristicValue`, not a quality class per characteristic name. The value properties are `sgml:valueInheresIn`, `xml1:isValueOf`, `hytime:dataValueInheresIn`, `dsssl:characteristicValueInheresIn`, and `xpath:isStringValueOf`, each a subproperty of `gufo:inheresIn`.
- `sgml:hasReferencingElement` and `sgml:hasReferencedElement` are functional subproperties of `gufo:mediates`. The example individual `sgml:memoXrefLink` names both elements. `hytime:HyperlinkAnchorRelator` has a minimum of two `hytime:mediatesAnchor`. The link element carries that relator through `hytime:hasAnchorRelator`. Link traversal stays an event. A link element and an architectural form stay objects.
- Whole-to-part names are inverses. `sgml:hasParser` inverts `sgml:parserComponentOf`. `sgml:hasEntityManager` inverts `sgml:entityManagerComponentOf`. `dsssl:hasPart` inverts `dsssl:partComponentOf`. `xml1:hasParent` is already in the part-to-whole direction: the child is the component. `grove:joinsGrove` inverts `grove:isMemberOfHypergrove` and keeps the hypergrove-to-grove triples.
- Participation has no family subproperty. The SGML parse A-box uses `gufo:participatedIn` directly: `sgml:memoDtd`, `sgml:exampleDocInstance`, and `sgml:parser` participated in `sgml:exampleParse`.

## Rules already in force

Import gUFO 1.0.0. Do not add social categories to gUFO. gUFO 1.0.0 has no UFO-C. The table above is where a normative class gets its stereotype.

Same construct: import the owner and use its IRI, and only when the owner's axioms still hold of the importer. A narrowing that keeps those axioms is a SubKind. The same idea under different constraints is a new IRI, with `alignsWith` in an alignment module. `xml1:Attribute` aligns with `sgml:Attribute`. Each specification keeps its own namespace.

XML elements stay XML elements. They do not subclass SGML elements. XPath nodes stay XPath nodes. They do not subclass XML elements. A HyTime document instance subclasses an SGML document instance. A HyTime link is an architectural form. It is not an SGML link process.

Citation of another standard is the referenced-publication Role on the one publication individual. Do not mint a second Kind, and do not mint a second individual, for the same edition. Citing modules do not import the markup A-box. They `owl:sameAs` the markup individual or re-assert its type in their own A-box.

A gate that loads a module which uses markup classes maps `https://hiltonroscoe.com/ns/gufo/markup#` to `gufo-markup/ontology/foundational.ttl` as a `SupportOntology`. When that module is not the first ontology file, the same Turtle file is also in the ontology file list. The OWL API resolves imports through those mappers at load time. An import axiom added after load is not resolved. Jena does not follow `owl:imports` on its own, so support files that the shapes must see are read into the Jena graph as well.

A gate that loads a citation-record module maps `https://hiltonroscoe.com/ns/gufo/citation#` to `gufo-citation/ontology/gufo-citation.ttl` as a `SupportOntology`. `CitationVocabulary.ontologyFile()` is that sibling checkout. The pin is the `gufo-citation` line in `ci/upstream.lock`. A reasoned spine does not import this ontology.

Ordered lists stay on the Collections Ontology. SGML model groups and element content use `co:List`. A `gufo:Collection` is for members that share one role and need no order. Grove membership of a grove in a hypergrove is that case.

A reasoned module does not import `https://hiltonroscoe.com/ns/gufo/coverage#`. It declares `cov:clauseNumber` in the module. Manifest and registry individuals stay in the specification namespace. Coverage status is one of `encoded`, `shacl-encoded`, `term-encoded`, `regex-encoded`, `not-applicable`, and `recorded`. Do not hand-edit `coverage.ttl`. Regenerate it from the generator when the generator is the source.

A class left without a gUFO stereotype needs a mapping-policy comment that says why. The SGML modules that already use this escape are the instance-syntax containers: prolog, other prolog, document instance set, tags, content, attribute specifications, references, processing instructions, system data, and `sgml:Esis`, plus the DTD-subset containers in the declarative core. New classes do not use that escape. IDREF is mapped.

Storage that can change while the document stays the same document stays a Phase: `sgml:IntegrallyStoredDocumentInstance`, `sgml:ReferenceFreeDocument`, and `sgml:ExternalReferenceFreeDocument`.

Keep these distinctions that the ontologies already draw. `dsssl:Language` is a natural language used for collation. `dsssl:DssslLanguage` is the class of the four DSSSL process languages and subclasses `markup:FormalLanguage`. `dsssl:OntologyDocument` is a document of an ontology, and it is not a standard. `xmlns:ErrataList` is its own publication SubKind, disjoint from `markup:Erratum`. `xpath:StatusUpdate` is a publication of its own, distinct from the XPath recommendation. Namespace-declaration classes stay SubKinds of `xml1:Attribute`.

Element, attribute, document, and parse stay in the specification ontology. They are not classes of `gufo-markup`. HyTime scheduling, location, and rendition classes keep the stereotypes they already have.

Definitions in Turtle stay original wording. Clause numbers stay factual references. Do not commit specification text. The local `specQuote` annotation property stays unused.

Competency questions change in the same edit as the axioms they lock. A green gate that still asks for a retired stereotype is a failed question. The shapes do not prove a stereotype was asserted. The audit script does.
