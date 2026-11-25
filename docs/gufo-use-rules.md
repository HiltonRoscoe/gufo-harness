# gUFO use rules

These are the checks `Gate` runs. A checked class that breaks one fails the gate. gUFO is version 1.0.0, IRI `http://purl.org/nemo/gufo#`.

The audit reads the named classes declared in the ontology files of that gate run. It does not re-check classes declared only in an import. Imports, including gUFO, answer the superclass walk. The stereotype, the quality property, the gloss, and the reason for `gufo:Object` are read from the ontology files themselves. A superclass's stereotype does not count, and `owl:equivalentClass` does not carry it.

The harness does not load the published specification ontologies. Those repositories fail their own `mvnw test` when they load a class that breaks a check. `scripts/stereotype-audit.mjs` lists classes from a text scan. It is not this audit, and a green profile, a green HermiT, or a green shape run does not prove these checks passed.

An individual is a particular. The class that classifies it also carries a stereotype, written as `rdf:type` of the class IRI. Ask the two questions in this order.

## Particular, then stereotype

Name the particular, then name the stereotype.

The particular is one of these, reached by an asserted `rdfs:subClassOf` chain of named classes (a union or an intersection counts each named class in it):

| Particular | Asserted superclass |
|---|---|
| object | `gufo:Object`, `gufo:FunctionalComplex`, `gufo:Collection`, or `gufo:Quantity` |
| intrinsic mode | `gufo:IntrinsicMode` |
| quality | `gufo:Quality` |
| relator | `gufo:Relator` |
| event | `gufo:Event` |
| situation | `gufo:Situation` |
| abstract individual | `gufo:AbstractIndividual` |

`gufo:Endurant`, `gufo:ConcreteIndividual`, and `owl:Thing` do not name a particular. A document and an element are functional complexes. An attribute is an intrinsic mode. A relationship is a relator. A happening is an event. A state of affairs is a situation. A rule-set is an abstract individual.

The stereotype is an asserted `rdf:type` on that class:

| Particular | Stereotype |
|---|---|
| one endurant particular (object, mode, quality, or relator) | `gufo:Kind`, `gufo:SubKind`, `gufo:Role`, `gufo:Phase`, `gufo:Category`, `gufo:Mixin`, `gufo:RoleMixin`, or `gufo:PhaseMixin` |
| more than one endurant particular | `gufo:Category`, `gufo:Mixin`, `gufo:RoleMixin`, or `gufo:PhaseMixin` |
| event | `gufo:EventType` |
| situation | `gufo:SituationType` |
| abstract individual | `gufo:AbstractIndividualType` |

A class with no particular and no stereotype fails both questions. A class that reaches a particular and does not assert a stereotype fails the stereotype question. Subclassing `gufo:Event` without `gufo:EventType` fails. A stereotype that belongs to a different particular fails. Two particulars that are not endurants fail. A mapping-policy comment does not stand in for a missing stereotype.

A class asserted only as `gufo:Type` names types rather than one of the seven particulars. That is the powertype answer. It does not excuse a second stereotype that still needs a particular.

A `gufo:Category`, `gufo:Mixin`, `gufo:RoleMixin`, or `gufo:PhaseMixin` may name its particulars on the kinds that are asserted subclasses in the same ontology files, instead of subclassing those particulars itself. One class cannot subclass both `gufo:FunctionalComplex` and `gufo:IntrinsicMode`. The category sits over those kinds.

## A quality uses gufo:hasQualityValue

A class whose particular is quality fails unless a quality superclass of it, including itself, is given a value in one of the two ways gUFO defines:

- `gufo:hasQualityValue`, or a datatype subproperty of it, with that quality class as its domain, or a minimum or exact cardinality of at least one on that property.
- `gufo:hasReifiedQualityValue`, or an object subproperty of it, in the same way. The reified value is a `gufo:QualityValue`.

The domain axiom gUFO already states, `gufo:hasQualityValue` on `gufo:ConcreteIndividual`, does not count. A subproperty of `gufo:inheresIn` does not count. A datatype property that is not under `gufo:hasQualityValue` does not count, including a literal carried by the mode the quality inheres in. The mode is not the value.

## A process gloss is an event

A gloss is an `rdfs:comment` or a `skos:definition`. After whitespace is collapsed, a sentence of that gloss is a process gloss when it starts with one of these, ignoring case. The article may be "a" or "an".

- "a process"
- "an event that", "an event in which", or "an event of"
- "a happening"
- "a run of"

A class with a process gloss fails unless its particular is event and its stereotype is `gufo:EventType`. A program, processor, engine, parser, or system is not a process gloss: those phrases do not match the patterns above. A later sentence that mentions an event does not make the class a process. The packing is an event. The program that packs is not that event.

A comment that a Kind of `gufo:Object` is legal does not excuse a process gloss.

## A Kind of gufo:Object needs a written reason

`gufo:Object` as a direct parent of a `gufo:Kind` fails unless an `rdfs:comment` on that class contains the phrase "no finer gUFO class". The match ignores case. The comment says why `gufo:FunctionalComplex`, `gufo:Collection`, and `gufo:Quantity` do not apply.

A direct parent that is already one of those three classes does not need the phrase. A boilerplate comment does not say it. This sentence does not pass:

> gUFO 1.0.0 has no UFO-C categories. Where this class is normative, it specializes gufo:Object or another endurant that does.

"gUFO has no social object" does not pass unless the same comment also contains "no finer gUFO class". The phrase on a superclass, or in `skos:definition` alone, does not pass. A SubKind, Role, or Phase whose parent is a Kind is not this check.

A publication is a Kind of `gufo:Object` only with that comment, because gUFO has no social object and a publication is not a functional complex, a collection, or a quantity. A document is a functional complex, not a bare object.

## Examples that pass

| Class | Particular | Stereotype | What satisfies the check |
|---|---|---|---|
| Document | object | Kind | `rdfs:subClassOf gufo:FunctionalComplex` |
| Basic document | object, via the document Kind | SubKind | the stereotype is asserted on this class |
| Valid document | object, via the document Kind | Role | the Role's parent is the Kind |
| Attribute | intrinsic mode | Kind | `rdfs:subClassOf gufo:IntrinsicMode` |
| Attribute value | quality | Kind | domain of a subproperty of `gufo:hasQualityValue`, or of `gufo:hasReifiedQualityValue` |
| Link | relator | Kind | `rdfs:subClassOf gufo:Relator` |
| Node | object and intrinsic mode, named by the two kinds below it | Category | `gufo:Category` over those kinds |
| Packing | event | EventType | gloss "A process that packs…" |
| Link traversal | event | EventType | gloss "An event in which…" |
| Engine | object | Kind | direct parent `gufo:Object`, and the comment contains "no finer gUFO class" |
| Element type | types | Type | `gufo:Type` and no endurant stereotype |
| Violation | situation | SituationType | `rdfs:subClassOf gufo:Situation` |
| Formal language | abstract individual | AbstractIndividualType | `rdfs:subClassOf gufo:AbstractIndividual` |

The same shapes as the failures are in `core/src/test/resources/fixture/use-rules/`. A conforming file passes the gate. Each other file fails it.
