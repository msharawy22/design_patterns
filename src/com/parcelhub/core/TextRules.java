package com.parcelhub.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shared checks for free-text fields that end up printed on courier labels (references,
 * delivery notes, contact names, streets). They reject symbols a label cannot carry and obvious
 * keyboard-mashing such as "fdfddfggfhfhfg" or "f'd,ndf'nmdf';ndf'b;,df".
 */
public final class TextRules {
    private TextRules() {
    }

    /** Order references: letters, digits and . _ / # - (e.g. "NG-1040", "PO 2026/77"). */
    private static final Pattern REFERENCE = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N} ._/#-]*");
    /** Person or company names: letters (any script), digits, spaces and . ' & , - */
    private static final Pattern NAME = Pattern.compile("[\\p{L}][\\p{L}\\p{N} .'&,-]*");
    /** Free text such as streets and delivery notes: letters, digits, spaces and common punctuation. */
    private static final Pattern FREE_TEXT = Pattern.compile("[\\p{L}\\p{N} .,:;'()/#&!?+\\-]*");
    private static final Pattern LATIN_WORD = Pattern.compile("[A-Za-z]+");

    /** Returns an error message, or null when the reference is acceptable (empty = not given). */
    public static String checkReference(String v) {
        if (v == null || v.isEmpty()) return null;
        if (v.length() > 30) return "Order reference can be at most 30 characters.";
        if (!REFERENCE.matcher(v).matches())
            return "Order reference may only contain letters, digits, spaces and . _ / # - (e.g. NG-1040).";
        return gibberish(v, "Order reference");
    }

    public static String checkNotes(String v) {
        if (v == null || v.isEmpty()) return null;
        if (v.length() > 120) return "Delivery notes can be at most 120 characters.";
        if (!FREE_TEXT.matcher(v).matches()) return "Delivery notes contain characters that cannot be printed on a label.";
        if (v.replaceAll("[^\\p{L}]", "").length() < 3) return "Delivery notes must be readable text (e.g. 'Call before delivery').";
        return gibberish(v, "Delivery notes");
    }

    public static String checkName(String v, String field) {
        if (v == null || v.trim().isEmpty()) return field + " is required.";
        if (v.length() > 60) return field + " can be at most 60 characters.";
        if (!NAME.matcher(v.trim()).matches()) return field + " may only contain letters, digits, spaces and . ' & , -";
        return gibberish(v, field);
    }

    public static String checkStreet(String v) {
        if (v == null || v.trim().isEmpty()) return "Street address is required.";
        if (v.length() > 80) return "Street address can be at most 80 characters.";
        if (!FREE_TEXT.matcher(v).matches()) return "Street address contains characters that cannot be printed on a label.";
        if (v.replaceAll("[^\\p{L}]", "").length() < 2) return "Street address must include a street name.";
        return gibberish(v, "Street address");
    }

    /**
     * Keyboard-mash detector for Latin text: a word of 5+ letters with no vowel ("fdfddfggfhfhfg"),
     * or one character repeated 5+ times ("aaaaa"). Other scripts (e.g. Arabic) are not checked.
     */
    private static String gibberish(String v, String field) {
        Matcher m = LATIN_WORD.matcher(v);
        while (m.find()) {
            String w = m.group().toLowerCase();
            if (w.length() >= 5 && !w.matches(".*[aeiouy].*")) return field + ": '" + m.group() + "' looks like random typing.";
            if (w.matches(".*(.)\\1{4,}.*")) return field + ": '" + m.group() + "' looks like random typing.";
        }
        return null;
    }
}
