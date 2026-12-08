package com.example.psa.util;

public final class Text {
    private Text() {}

    public static String clean(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}