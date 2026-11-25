package com.hiltonroscoe.gufo.harness.gate;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * A requirement sentence cannot be closed by a boilerplate recorded rationale.
 * The provisions file is the table written by the provision extractor:
 * clause number, keyword, sentence, separated by tabs.
 */
public final class RequirementCoverage {

    public static final Set<String> REQUIREMENTS = Set.of(
            "MUST", "MUST NOT", "REQUIRED", "SHALL", "SHALL NOT");

    private static final List<String> BOILERPLATE = List.of(
            "not an axiomatizable concept",
            "not axiomatized as an ontology element",
            "motivational/informative",
            "recorded elsewhere");

    private RequirementCoverage() {}

    public static Map<String, List<String>> requirementsByClause(Path provisionsFile) throws IOException {
        var found = new LinkedHashMap<String, List<String>>();
        if (provisionsFile == null || !Files.isRegularFile(provisionsFile)) {
            return found;
        }
        for (String line : Files.readString(provisionsFile, StandardCharsets.UTF_8).split("\\R")) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\t", 3);
            if (parts.length < 3) {
                throw new IllegalArgumentException("provision row needs clause, keyword, and sentence: " + line);
            }
            String keyword = parts[1].trim().toUpperCase(Locale.ROOT);
            if (!REQUIREMENTS.contains(keyword)) {
                continue;
            }
            found.computeIfAbsent(parts[0].trim(), key -> new ArrayList<>()).add(keyword);
        }
        return found;
    }

    public static boolean isBoilerplate(String rationale) {
        if (rationale == null || rationale.isBlank()) {
            return false;
        }
        String text = rationale.toLowerCase(Locale.ROOT);
        for (String phrase : BOILERPLATE) {
            if (text.contains(phrase)) {
                return true;
            }
        }
        return false;
    }

    /**
     * True when {@code clause} has a requirement keyword and a recorded rationale
     * is one of the boilerplate sentences.
     */
    public static boolean boilerplateOnRequirement(
            String clause, List<String> rationales, Map<String, List<String>> requirements) {
        List<String> keywords = requirements.get(clause);
        if (keywords == null || keywords.isEmpty() || rationales == null) {
            return false;
        }
        return rationales.stream().anyMatch(RequirementCoverage::isBoilerplate);
    }
}
