package com.hiltonroscoe.gufo.harness.gate;

import java.util.List;

/**
 * Result of one gate run. The run passes when every present sub-check passes.
 * A null coverage result means the run did not ask for a coverage check.
 */
public record GateResult(
        ProfileResult profile,
        ReasonerResult reasoner,
        ShaclResult shacl,
        UseRulesResult useRules,
        List<CqResult> competencyQuestions,
        CoverageResult coverage,
        ReferenceResult reference
) {
    public boolean passed() {
        boolean coverageOk = coverage == null || coverage.passed();
        boolean referenceOk = reference == null || reference.passed();
        return profile.passed()
                && reasoner.passed()
                && shacl.passed()
                && useRules.passed()
                && competencyQuestions.stream().allMatch(CqResult::passed)
                && coverageOk
                && referenceOk;
    }

    public String report() {
        var sb = new StringBuilder(256);
        sb.append("=== GATE RESULT: ").append(passed() ? "PASS" : "FAIL").append(" ===\n");
        sb.append("  ").append(profile).append('\n');
        sb.append("  ").append(reasoner).append('\n');
        sb.append("  ").append(shacl).append('\n');
        sb.append("  ").append(useRules).append('\n');
        sb.append("  --- Competency Questions ---\n");
        for (var cq : competencyQuestions) {
            sb.append("  ").append(cq).append('\n');
        }
        if (coverage != null) {
            sb.append("  ").append(coverage).append('\n');
        }
        if (reference != null) {
            sb.append("  ").append(reference).append('\n');
        }
        if (!passed()) {
            sb.append("  Remediation: triage with skills/ontology-inconsistency-triage/SKILL.md, ")
                    .append("skills/ontologize-spec/SKILL.md, and gufo-harness/docs/gufo-use-rules.md.\n");
        }
        return sb.toString();
    }

    /** OWL 2 DL profile check. */
    public record ProfileResult(List<String> violations) {
        public boolean passed() {
            return violations.isEmpty();
        }

        @Override
        public String toString() {
            if (violations.isEmpty()) {
                return "OWL 2 DL Profile: PASS";
            }
            var detail = new StringBuilder("OWL 2 DL Profile: FAIL (" + violations.size() + " violations)\n");
            violations.stream().limit(5).forEach(v -> detail.append("  ").append(v).append('\n'));
            return detail.toString();
        }
    }

    /** HermiT consistency and coherence. Coherence means no named class other than owl:Nothing is unsatisfiable. */
    public record ReasonerResult(boolean consistent, boolean coherent, List<String> unsatisfiableClasses) {
        public boolean passed() {
            return consistent && coherent;
        }

        @Override
        public String toString() {
            var label = passed() ? "PASS" : "FAIL";
            var detail = "consistent=%b, coherent=%b".formatted(consistent, coherent);
            if (!unsatisfiableClasses.isEmpty()) {
                detail += ", unsatisfiable=" + unsatisfiableClasses;
            }
            return "HermiT: %s (%s)".formatted(label, detail);
        }
    }

    /**
     * gUFO use-rules audit of the asserted graph. A violation is one checked
     * class breaking one rule in {@code docs/gufo-use-rules.md}.
     */
    public record UseRulesResult(List<String> violations) {
        public boolean passed() {
            return violations.isEmpty();
        }

        @Override
        public String toString() {
            if (violations.isEmpty()) {
                return "gUFO use rules: PASS";
            }
            var detail = new StringBuilder("gUFO use rules: FAIL (" + violations.size() + " violations)\n");
            violations.stream().limit(12).forEach(v -> detail.append("  ").append(v).append('\n'));
            return detail.toString();
        }
    }

    /** SHACL validation of the asserted graph. */
    public record ShaclResult(List<String> violations) {
        public boolean passed() {
            return violations.isEmpty();
        }

        @Override
        public String toString() {
            if (violations.isEmpty()) {
                return "SHACL (gUFO shapes): PASS (conforms)";
            }
            var detail = new StringBuilder("SHACL (gUFO shapes): FAIL (" + violations.size() + " violations)\n");
            violations.stream().limit(5).forEach(v -> detail.append("  ").append(v).append('\n'));
            return detail.toString();
        }
    }

    /** One competency question. */
    public record CqResult(String id, String query, int expected, int actual) {
        public boolean passed() {
            return actual >= 0 && expected == actual;
        }

        @Override
        public String toString() {
            if (actual < 0) {
                return "CQ[%s]: FAIL (open-world negative does not count)".formatted(id);
            }
            var label = passed() ? "PASS" : "FAIL";
            return "CQ[%s]: %s (expected=%d, actual=%d)".formatted(id, label, expected, actual);
        }
    }

    /**
     * Shared-owner, alignment-property, and edition-import checks.
     * A violation is one reference-procedure row the module broke.
     */
    public record ReferenceResult(List<String> violations) {
        public boolean passed() {
            return violations.isEmpty();
        }

        @Override
        public String toString() {
            if (violations.isEmpty()) {
                return "Reference procedure: PASS";
            }
            var detail = new StringBuilder("Reference procedure: FAIL (" + violations.size() + " violations)\n");
            violations.stream().limit(12).forEach(v -> detail.append("  ").append(v).append('\n'));
            return detail.toString();
        }
    }

    /**
     * Clause coverage.
     *
     * @param expectedClauses   in-scope leaf numbers
     * @param missingClauses    in-scope leaves with no registry entry
     * @param invalidClauses    registry entries whose status is not valid
     * @param fabricatedClauses registry clause numbers that are not manifest leaves
     */
    public record CoverageResult(
            List<String> expectedClauses,
            List<String> missingClauses,
            List<String> invalidClauses,
            List<String> fabricatedClauses
    ) {
        public boolean passed() {
            return missingClauses.isEmpty() && invalidClauses.isEmpty() && fabricatedClauses.isEmpty();
        }

        @Override
        public String toString() {
            if (passed()) {
                return "Coverage: PASS (" + expectedClauses.size() + " in-scope leaves covered)";
            }
            var sb = new StringBuilder("Coverage: FAIL");
            if (!missingClauses.isEmpty()) {
                sb.append(" (").append(missingClauses.size()).append(" missing: ").append(missingClauses).append(')');
            }
            if (!invalidClauses.isEmpty()) {
                sb.append(" (").append(invalidClauses.size()).append(" invalid: ").append(invalidClauses).append(')');
            }
            if (!fabricatedClauses.isEmpty()) {
                sb.append(" (").append(fabricatedClauses.size()).append(" fabricated: ").append(fabricatedClauses).append(')');
            }
            return sb.toString();
        }
    }
}
