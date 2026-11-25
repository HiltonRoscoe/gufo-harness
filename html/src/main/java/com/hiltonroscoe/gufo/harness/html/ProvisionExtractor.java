package com.hiltonroscoe.gufo.harness.html;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Section tree, production identifiers, and requirement sentences from a pinned
 * edition. The extractor does not assign a phase, a stereotype, or a reference row.
 * <p>
 * {@link Conformance#RFC_2119} uses the uppercase RFC 2119 words.
 * {@link Conformance#ISO} uses shall / should / may. Re-running the extractor
 * on the same text returns the same identifiers and the same sentences.
 */
public final class ProvisionExtractor {

    public enum Conformance {
        RFC_2119,
        ISO
    }

    public record Section(String id, String title, String parentId) {}

    public record Production(String id, String name, String sectionId) {}

    public record Provision(String sectionId, String keyword, String sentence) {}

    public record Manifest(List<Section> sections, List<Production> productions, List<Provision> provisions) {}

    private static final Pattern HEADING = Pattern.compile("(?is)<h([1-6])([^>]*)>(.*?)</h\\1>");
    private static final Pattern ID_ATTR = Pattern.compile("(?i)\\bid\\s*=\\s*['\"]([^'\"]+)['\"]");
    private static final Pattern TAG = Pattern.compile("<[^>]+>");
    private static final Pattern COMMENT = Pattern.compile("(?s)<!--.*?-->");
    private static final Pattern TEXT_SECTION = Pattern.compile("(?m)^(\\d+(?:\\.\\d+)*)\\.?\\s+(\\S.*?)$");
    private static final Pattern PRODUCTION = Pattern.compile("\\[(\\d+[a-z]?)\\]\\s*([A-Za-z_][\\w.-]*)\\s*::=");
    private static final Pattern RFC_WORD = Pattern.compile(
            "\\b(MUST NOT|MUST|REQUIRED|SHALL NOT|SHALL|SHOULD NOT|SHOULD|RECOMMENDED|MAY|OPTIONAL)\\b");
    private static final Pattern ISO_WORD = Pattern.compile(
            "(?i)\\b(shall not|shall|should not|should|may)\\b");

    private ProvisionExtractor() {}

    public static Manifest extractHtml(String html, Conformance conformance) {
        String source = html == null ? "" : html;
        Matcher headings = HEADING.matcher(source);
        var found = new ArrayList<Heading>();
        while (headings.find()) {
            found.add(new Heading(
                    Integer.parseInt(headings.group(1)),
                    attributeId(headings.group(2)),
                    plain(headings.group(3)),
                    headings.start(),
                    headings.end()));
        }
        if (found.isEmpty()) {
            return fromRegions(List.of(new Region("document", "document", null, plain(source))), conformance);
        }
        var regions = new ArrayList<Region>();
        var stack = new ArrayDeque<Open>();
        for (int i = 0; i < found.size(); i++) {
            Heading heading = found.get(i);
            while (!stack.isEmpty() && heading.level <= stack.peek().level) {
                stack.pop();
            }
            String parent = stack.isEmpty() ? null : stack.peek().id;
            String id = heading.id;
            if (id == null) {
                int from = i == 0 ? 0 : found.get(i - 1).end;
                id = lastId(source.substring(from, heading.start));
            }
            if (id == null) {
                id = slug(heading.title);
            }
            int bodyStart = heading.end;
            int bodyEnd = i + 1 < found.size() ? found.get(i + 1).start : source.length();
            regions.add(new Region(id, heading.title, parent, plain(source.substring(bodyStart, bodyEnd))));
            stack.push(new Open(heading.level, id));
        }
        return fromRegions(regions, conformance);
    }

    public static Manifest extractText(String text, Conformance conformance) {
        String source = text == null ? "" : text;
        Matcher sections = TEXT_SECTION.matcher(source);
        var found = new ArrayList<Heading>();
        while (sections.find()) {
            found.add(new Heading(1, sections.group(1), sections.group(2).trim(), sections.start(), sections.end()));
        }
        if (found.isEmpty()) {
            return fromRegions(List.of(new Region("document", "document", null, plain(source))), conformance);
        }
        var regions = new ArrayList<Region>();
        for (int i = 0; i < found.size(); i++) {
            Heading heading = found.get(i);
            int bodyEnd = i + 1 < found.size() ? found.get(i + 1).start : source.length();
            String parent = parentNumber(heading.id);
            regions.add(new Region(heading.id, heading.title, parent, plain(source.substring(heading.end, bodyEnd))));
        }
        return fromRegions(regions, conformance);
    }

    /**
     * Tab-separated clause number, keyword, and sentence. The coverage check
     * reads this table. A requirement keyword is {@code MUST}, {@code MUST NOT},
     * {@code REQUIRED}, {@code SHALL}, or {@code SHALL NOT}.
     */
    public static String requirementsTable(Manifest manifest) {
        var table = new StringBuilder();
        for (Provision provision : manifest.provisions()) {
            table.append(provision.sectionId()).append('\t')
                    .append(provision.keyword()).append('\t')
                    .append(provision.sentence().replace('\t', ' ').replace('\n', ' '))
                    .append('\n');
        }
        return table.toString();
    }

    private static Manifest fromRegions(List<Region> regions, Conformance conformance) {
        var sections = new ArrayList<Section>();
        var productions = new ArrayList<Production>();
        var provisions = new ArrayList<Provision>();
        for (Region region : regions) {
            sections.add(new Section(region.id, region.title, region.parentId));
            Matcher productionsInRegion = PRODUCTION.matcher(region.text);
            while (productionsInRegion.find()) {
                productions.add(new Production(productionsInRegion.group(1), productionsInRegion.group(2), region.id));
            }
            for (String sentence : sentences(region.text)) {
                String keyword = keyword(sentence, conformance);
                if (keyword != null) {
                    provisions.add(new Provision(region.id, keyword, sentence));
                }
            }
        }
        return new Manifest(List.copyOf(sections), List.copyOf(productions), List.copyOf(provisions));
    }

    private static List<String> sentences(String text) {
        String normalized = text.replaceAll("\\s+", " ").trim();
        if (normalized.isEmpty()) {
            return List.of();
        }
        var sentences = new ArrayList<String>();
        for (String sentence : normalized.split("(?<=[.!?])\\s+")) {
            if (!sentence.isBlank()) {
                sentences.add(sentence.trim());
            }
        }
        return sentences;
    }

    private static String keyword(String sentence, Conformance conformance) {
        Matcher matcher = (conformance == Conformance.ISO ? ISO_WORD : RFC_WORD).matcher(sentence);
        if (!matcher.find()) {
            return null;
        }
        return matcher.group(1).toUpperCase(Locale.ROOT);
    }

    private static String parentNumber(String sectionNumber) {
        int dot = sectionNumber.lastIndexOf('.');
        if (dot <= 0) {
            return null;
        }
        return sectionNumber.substring(0, dot);
    }

    private static String lastId(String beforeHeading) {
        Matcher ids = ID_ATTR.matcher(beforeHeading);
        String id = null;
        while (ids.find()) {
            id = ids.group(1);
        }
        return id;
    }

    private static String attributeId(String attributes) {
        Matcher ids = ID_ATTR.matcher(attributes);
        return ids.find() ? ids.group(1) : null;
    }

    private static String plain(String html) {
        String withoutComments = COMMENT.matcher(html).replaceAll(" ");
        String withoutTags = TAG.matcher(withoutComments).replaceAll(" ");
        return withoutTags
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'");
    }

    private static String slug(String title) {
        String slug = title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        return slug.isEmpty() ? "section" : slug;
    }

    private record Heading(int level, String id, String title, int start, int end) {}

    private record Open(int level, String id) {}

    private record Region(String id, String title, String parentId, String text) {}
}
