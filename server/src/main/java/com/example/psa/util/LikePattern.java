package com.example.psa.util;

import java.util.Locale;

/**
 * Builds LIKE patterns from what the user typed. '%' and '_' are escaped so they are
 * matched literally; queries must say {@code like :pattern escape '!'}.
 * Lowercased, so compare against {@code lower(column)}.
 */
public final class LikePattern {
    public static final char ESCAPE = '!';

    private LikePattern() {}

    /** "%term%", or "" when blank (queries treat "" as "no filter"). */
    public static String contains(String raw) {
        String t = term(raw);
        return t.isEmpty() ? "" : "%" + escape(t) + "%";
    }

    /** "term%": for ranking prefix matches first. "" when blank. */
    public static String startsWith(String raw) {
        String t = term(raw);
        return t.isEmpty() ? "" : escape(t) + "%";
    }

    /** Trimmed and lowercased, not escaped: for equality checks. */
    public static String term(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    private static String escape(String s) {
        return s.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
