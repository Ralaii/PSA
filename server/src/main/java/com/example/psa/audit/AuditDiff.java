package com.example.psa.audit;

import java.lang.reflect.RecordComponent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Field-by-field changes between two snapshots of the same record type, for AuditEntry.changes. */
public final class AuditDiff {
    private AuditDiff() {}

    /** Marker written instead of the old and new values of a masked field. */
    public static final String MASKED = "changed";

    /**
     * Returns {field: {from, to}} for every component that differs.
     * Values are stored as strings. Fields in maskedFields are recorded as changed without their values.
     */
    public static <R extends Record> Map<String, Object> between(R before, R after, Set<String> maskedFields) {
        Map<String, Object> changes = new LinkedHashMap<>();
        for (RecordComponent c : before.getClass().getRecordComponents()) {
            Object from = read(c, before);
            Object to = read(c, after);
            if (Objects.equals(from, to)) continue;

            if (maskedFields.contains(c.getName())) {
                changes.put(c.getName(), MASKED);
            } else {
                Map<String, Object> pair = new LinkedHashMap<>();
                pair.put("from", from == null ? null : from.toString());
                pair.put("to", to == null ? null : to.toString());
                changes.put(c.getName(), pair);
            }
        }
        return changes;
    }

    private static Object read(RecordComponent c, Record r) {
        try {
            return c.getAccessor().invoke(r);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Can't read " + c.getName(), ex);
        }
    }
}
