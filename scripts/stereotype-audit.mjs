// Lists named classes that subclass an event or a situation without the
// matching gUFO stereotype, and named classes that subclass a Kind without
// SubKind, Role, Phase, or another settled stereotype.
// Usage: node scripts/stereotype-audit.mjs <ontology-dir> [<more dirs>]
// Text scan. Confirm each reported line before adding a stereotype.
// See docs/gufo-use-rules.md.
import fs from "node:fs";
import path from "node:path";

const STEREOTYPES = new Set([
  "http://purl.org/nemo/gufo#Kind",
  "http://purl.org/nemo/gufo#SubKind",
  "http://purl.org/nemo/gufo#Role",
  "http://purl.org/nemo/gufo#Phase",
  "http://purl.org/nemo/gufo#Category",
  "http://purl.org/nemo/gufo#RoleMixin",
  "http://purl.org/nemo/gufo#Mixin",
  "http://purl.org/nemo/gufo#PhaseMixin",
  "http://purl.org/nemo/gufo#EventType",
  "http://purl.org/nemo/gufo#SituationType",
  "http://purl.org/nemo/gufo#AbstractIndividualType",
  "http://purl.org/nemo/gufo#Type",
  "http://purl.org/nemo/gufo#Quality",
  "http://purl.org/nemo/gufo#IntrinsicMode",
  "http://purl.org/nemo/gufo#Relator",
]);

const EVENT = "http://purl.org/nemo/gufo#Event";
const SITUATION = "http://purl.org/nemo/gufo#Situation";
const KIND = "http://purl.org/nemo/gufo#Kind";
const SUBKIND = "http://purl.org/nemo/gufo#SubKind";
const EVENT_TYPE = "http://purl.org/nemo/gufo#EventType";
const SITUATION_TYPE = "http://purl.org/nemo/gufo#SituationType";
const TYPE = "http://www.w3.org/2002/07/owl#Class";

function skipString(text, i) {
  const triple = text.startsWith('"""', i) ? '"""' : text.startsWith("'''", i) ? "'''" : null;
  if (triple) {
    let j = i + 3;
    while (j < text.length && !text.startsWith(triple, j)) {
      if (text[j] === "\\") j += 2;
      else j++;
    }
    return j + 3;
  }
  const q = text[i];
  let j = i + 1;
  while (j < text.length && text[j] !== q) {
    if (text[j] === "\\") j += 2;
    else j++;
  }
  return j + 1;
}

function stripComments(text) {
  let out = "";
  let i = 0;
  while (i < text.length) {
    const c = text[i];
    if (c === '"' || c === "'") {
      const end = skipString(text, i);
      out += text.slice(i, end);
      i = end;
      continue;
    }
    if (c === "<") {
      const end = text.indexOf(">", i);
      out += end < 0 ? text.slice(i) : text.slice(i, end + 1);
      i = end < 0 ? text.length : end + 1;
      continue;
    }
    if (c === "#") {
      while (i < text.length && text[i] !== "\n") i++;
      continue;
    }
    out += c;
    i++;
  }
  return out;
}

function prefixesOf(text) {
  const prefixes = new Map();
  const re = /@prefix\s+([A-Za-z][\w.-]*):\s*<([^>]+)>/g;
  let m;
  while ((m = re.exec(text))) prefixes.set(m[1], m[2]);
  return prefixes;
}

function expand(token, prefixes) {
  if (!token || token.startsWith("_:")) return null;
  if (token.startsWith("<") && token.endsWith(">")) return token.slice(1, -1);
  const colon = token.indexOf(":");
  if (colon <= 0) return null;
  const ns = prefixes.get(token.slice(0, colon));
  if (!ns) return null;
  return ns + token.slice(colon + 1);
}

function statements(text) {
  const parts = [];
  let buf = "";
  let depth = 0;
  for (let i = 0; i < text.length; i++) {
    const c = text[i];
    if (c === '"' || c === "'") {
      const end = skipString(text, i);
      buf += text.slice(i, end);
      i = end - 1;
      continue;
    }
    if (c === "<") {
      const end = text.indexOf(">", i);
      const stop = end < 0 ? text.length : end + 1;
      buf += text.slice(i, stop);
      i = stop - 1;
      continue;
    }
    if (c === "[" || c === "(") depth++;
    if ((c === "]" || c === ")") && depth > 0) depth--;
    if (c === "." && depth === 0) {
      parts.push(buf);
      buf = "";
      continue;
    }
    buf += c;
  }
  return parts;
}

function irisIn(fragment, prefixes) {
  const found = [];
  const re = /(?:<[^>]+>|[A-Za-z][\w.-]*:[A-Za-z_][\w.-]*)/g;
  let m;
  while ((m = re.exec(fragment))) {
    const iri = expand(m[0], prefixes);
    if (iri) found.push(iri);
  }
  return found;
}

function loadDir(dir) {
  const types = new Map();
  const subs = new Map();
  const files = fs.readdirSync(dir).filter((f) => f.endsWith(".ttl") && !f.includes("coverage") && !f.includes("glossary") && !f.includes("clauses"));
  for (const file of files) {
    const raw = fs.readFileSync(path.join(dir, file), "utf8");
    const text = stripComments(raw);
    const prefixes = prefixesOf(text);
    const sts = statements(text);
    for (const st of sts) {
      const typeAt = st.search(/\sa\s/);
      if (typeAt < 0) continue;
      const subjectTok = st.slice(0, typeAt).trim().split(/\s+/).pop();
      const subject = expand(subjectTok, prefixes);
      if (!subject) continue;
      const rest = st.slice(typeAt);
      const chunks = rest.split(";");
      for (const chunk of chunks) {
        if (/\sa\s/.test(chunk) || /\brdf:type\b/.test(chunk)) {
          for (const iri of irisIn(chunk, prefixes)) {
            if (iri === subject) continue;
            if (!types.has(subject)) types.set(subject, new Set());
            types.get(subject).add(iri);
          }
        }
        const subAt = chunk.indexOf("rdfs:subClassOf");
        if (subAt >= 0) {
          const after = chunk.slice(subAt + "rdfs:subClassOf".length);
          const named = after.split(",")[0];
          for (const iri of irisIn(named, prefixes)) {
            if (iri.startsWith("http://www.w3.org/2002/07/owl#")) continue;
            if (!subs.has(subject)) subs.set(subject, new Set());
            subs.get(subject).add(iri);
          }
        }
      }
    }
  }
  return { types, subs };
}

function reaches(start, subs, targets) {
  const seen = new Set();
  const stack = [start];
  while (stack.length) {
    const cur = stack.pop();
    if (seen.has(cur)) continue;
    seen.add(cur);
    if (targets.has(cur)) return true;
    for (const p of subs.get(cur) ?? []) stack.push(p);
  }
  return false;
}

function local(iri) {
  const cut = Math.max(iri.lastIndexOf("#"), iri.lastIndexOf("/"));
  return iri.slice(cut + 1);
}

function audit(dir) {
  const { types, subs } = loadDir(dir);
  const classes = [...types.entries()].filter(([, ts]) => ts.has(TYPE)).map(([iri]) => iri);
  const eventRoots = new Set([EVENT]);
  const situationRoots = new Set([SITUATION]);
  const kindRoots = new Set();
  for (const iri of classes) {
    const ts = types.get(iri);
    if (ts.has(EVENT_TYPE)) eventRoots.add(iri);
    if (ts.has(SITUATION_TYPE)) situationRoots.add(iri);
    if (ts.has(KIND)) kindRoots.add(iri);
  }
  const missingEvent = [];
  const missingSituation = [];
  const missingSubKind = [];
  for (const iri of classes) {
    const ts = types.get(iri);
    const hasStereotype = [...ts].some((t) => STEREOTYPES.has(t));
    const punned = [...ts].some((t) => t.endsWith("Form") || t.includes("Type") && !t.includes("gufo#"));
    if (reaches(iri, subs, eventRoots) && !ts.has(EVENT_TYPE) && !ts.has("http://purl.org/nemo/gufo#Event")) {
      missingEvent.push(local(iri) + (punned ? " [pun]" : ""));
    }
    if (reaches(iri, subs, situationRoots) && !ts.has(SITUATION_TYPE) && !ts.has(SITUATION)) {
      missingSituation.push(local(iri) + (punned ? " [pun]" : ""));
    }
    if (!hasStereotype && reaches(iri, subs, kindRoots)) {
      missingSubKind.push(local(iri));
    }
  }
  const show = (title, rows) => {
    console.log(`\n${title} (${rows.length})`);
    for (const row of rows.sort()) console.log("  " + row);
  };
  console.log("\n== " + dir);
  console.log("classes " + classes.length);
  show("subclass of event, no EventType", missingEvent);
  show("subclass of situation, no SituationType", missingSituation);
  show("subclass of Kind, no stereotype", missingSubKind);
}

for (const dir of process.argv.slice(2)) audit(dir);
