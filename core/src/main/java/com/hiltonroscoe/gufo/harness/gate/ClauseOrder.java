package com.hiltonroscoe.gufo.harness.gate;

/**
 * Sort key for clause numbers used by the coverage report.
 * Numbered clauses sort first, then other tokens, then lettered annexes.
 * Numeric pieces are compared as integers. A token that is not a number is kept
 * as text, so values such as {@code NT-1}, {@code 3.2.1-det}, {@code Cor.1},
 * and {@code sgml:4.35} all have a key.
 */
public final class ClauseOrder {

    private ClauseOrder() {}

    public static String orderKey(String clauseNumber) {
        String local = clauseNumber;
        String standard = "";
        int colon = clauseNumber.indexOf(':');
        if (colon > 0 && colon < clauseNumber.length() - 1 && !clauseNumber.startsWith("http")) {
            standard = clauseNumber.substring(0, colon);
            local = clauseNumber.substring(colon + 1);
        }
        var sb = new StringBuilder(standard).append('|');
        if (isAnnex(local)) {
            sb.append('Z').append(local.charAt(0));
            if (local.length() > 2) {
                appendParts(sb, local.substring(2));
            }
        } else {
            sb.append('A');
            appendParts(sb, local);
        }
        return sb.toString();
    }

    private static boolean isAnnex(String n) {
        if (n.isEmpty()) {
            return false;
        }
        char first = n.charAt(0);
        if (first < 'A' || first > 'Z') {
            return false;
        }
        if (n.length() == 1) {
            return true;
        }
        if (n.charAt(1) != '.') {
            return false;
        }
        return isDottedIntegers(n.substring(2));
    }

    private static boolean isDottedIntegers(String n) {
        if (n.isEmpty()) {
            return false;
        }
        for (String part : n.split("\\.", -1)) {
            if (part.isEmpty() || !part.chars().allMatch(Character::isDigit)) {
                return false;
            }
        }
        return true;
    }

    private static void appendParts(StringBuilder sb, String text) {
        for (String part : text.split("[./-]")) {
            if (part.isEmpty()) {
                continue;
            }
            if (part.chars().allMatch(Character::isDigit)) {
                try {
                    sb.append(String.format("%05d", Integer.parseInt(part)));
                } catch (NumberFormatException ex) {
                    sb.append('~').append(part);
                }
            } else {
                sb.append('~').append(part);
            }
        }
    }
}
