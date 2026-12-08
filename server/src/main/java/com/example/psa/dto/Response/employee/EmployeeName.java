package com.example.psa.dto.response.employee;

/** Builds the display name used in employee responses: "First M. Last". */
public final class EmployeeName {

    private EmployeeName() {
    }

    public static String format(String first, String middle, String last) {
        StringBuilder sb = new StringBuilder();
        append(sb, first);
        if (middle != null && !middle.isBlank()) {
            append(sb, Character.toUpperCase(middle.trim().charAt(0)) + ".");
        }
        append(sb, last);
        return sb.toString();
    }

    private static void append(StringBuilder sb, String part) {
        if (part == null || part.isBlank()) return;
        if (!sb.isEmpty()) sb.append(' ');
        sb.append(part.trim());
    }
}
