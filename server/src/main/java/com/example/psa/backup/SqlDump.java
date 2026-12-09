package com.example.psa.backup;

import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.sql.ResultSet;
import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Writes database/data.sql: every row of every table as INSERT statements, parents first, for a
 * database already at the same schema version (the app migrates an empty one when it starts).
 * Only literal values are written ('text' or NULL), which is all {@link SqlDumpReader} accepts back.
 */
public final class SqlDump {
    static final String VERSION_PREFIX = "-- schema-version: ";
    private static final Pattern VERSION_LINE = Pattern.compile("^-- schema-version: (\\S+)\\s*$", Pattern.MULTILINE);
    private static final int ROWS_PER_INSERT = 200;

    private SqlDump() {}

    public record Stats(int tables, long rows) {}

    public static Stats write(JdbcTemplate jdbc, SchemaInfo schema, String schemaVersion, Instant createdAt, Writer out)
            throws IOException {
        SchemaInfo.InsertPlan plan = schema.insertPlan();
        List<String> dumped = plan.order().stream()
                .filter(t -> !SchemaInfo.CLEARED_TABLES.contains(t))
                .toList();

        out.write("-- PSA backup: database data\n");
        out.write(VERSION_PREFIX + schemaVersion + "\n");
        out.write("-- created: " + createdAt + "\n");
        out.write("--\n");
        out.write("-- Restore it from Settings > Backup (Super Admin), or by hand into a database the app has\n");
        out.write("-- already migrated to the same schema version, connected as the owner of the tables:\n");
        out.write("--   psql -v ON_ERROR_STOP=1 -f data.sql\n");
        out.write("-- It empties every table first. Keep this file private: it holds personal data and password hashes.\n\n");
        out.write("BEGIN;\n");
        out.write("SET standard_conforming_strings = on;\n\n");

        List<String> all = new ArrayList<>(plan.order());
        out.write("TRUNCATE TABLE " + String.join(", ", all.stream().map(SqlDump::quote).toList()) + " RESTART IDENTITY;\n\n");

        int tables = 0;
        long rows = 0;
        List<String> updates = new ArrayList<>();
        for (String name : dumped) {
            SchemaInfo.Table table = schema.table(name).orElseThrow();
            rows += writeTable(jdbc, table, plan.deferredFor(name), out, updates);
            tables++;
        }
        if (!updates.isEmpty()) {
            out.write("-- links within or between tables, set once every row exists\n");
            for (String u : updates) out.write(u);
            out.write("\n");
        }
        for (SchemaInfo.Table t : schema.tables()) {
            for (SchemaInfo.Column c : t.columns()) {
                if (!c.sequence()) continue;
                out.write("SELECT setval(pg_get_serial_sequence(" + literal(quote(t.name())) + ", " + literal(c.name())
                        + "), coalesce((SELECT max(" + quote(c.name()) + ") FROM " + quote(t.name()) + "), 0) + 1, false);\n");
            }
        }
        out.write("COMMIT;\n");
        out.flush();
        return new Stats(tables, rows);
    }

    private static long writeTable(JdbcTemplate jdbc, SchemaInfo.Table table, Set<String> deferred, Writer out,
                                   List<String> updates) {
        List<SchemaInfo.Column> cols = table.dataColumns();
        boolean overriding = cols.stream().anyMatch(SchemaInfo.Column::identityAlways);
        String head = "INSERT INTO " + quote(table.name()) + " ("
                + String.join(", ", cols.stream().map(c -> quote(c.name())).toList()) + ")"
                + (overriding ? " OVERRIDING SYSTEM VALUE" : "") + " VALUES\n";
        // a stable order makes two backups of the same data identical
        String orderBy = table.primaryKey().isEmpty() ? "" : " ORDER BY "
                + String.join(", ", table.primaryKey().stream().map(SqlDump::quote).toList());
        String sql = "SELECT " + String.join(", ", cols.stream().map(c -> quote(c.name()) + "::text").toList())
                + " FROM " + quote(table.name()) + orderBy;

        long[] count = {0};
        try {
            jdbc.query(con -> {
                var ps = con.prepareStatement(sql, ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY);
                ps.setFetchSize(500);
                return ps;
            }, (ResultSet rs) -> {
                try {
                    if (count[0] % ROWS_PER_INSERT == 0) {
                        if (count[0] > 0) out.write(";\n");
                        else out.write("-- " + table.name() + "\n");
                        out.write(head);
                    } else {
                        out.write(",\n");
                    }
                    List<String> values = new ArrayList<>(cols.size());
                    Map<String, String> later = new LinkedHashMap<>();
                    for (int i = 0; i < cols.size(); i++) {
                        String v = rs.getString(i + 1);
                        String name = cols.get(i).name();
                        if (v != null && deferred.contains(name)) {
                            later.put(name, v);
                            v = null;
                        }
                        values.add(v == null ? "NULL" : literal(v));
                    }
                    out.write("  (" + String.join(", ", values) + ")");
                    if (!later.isEmpty()) {
                        List<String> set = later.entrySet().stream()
                                .map(e -> quote(e.getKey()) + " = " + literal(e.getValue())).toList();
                        List<String> where = new ArrayList<>();
                        for (String pk : table.primaryKey()) {
                            String pv = rs.getString(indexOf(cols, pk) + 1);
                            where.add(quote(pk) + " = " + (pv == null ? "NULL" : literal(pv)));
                        }
                        updates.add("UPDATE " + quote(table.name()) + " SET " + String.join(", ", set)
                                + " WHERE " + String.join(" AND ", where) + ";\n");
                    }
                    count[0]++;
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
            if (count[0] > 0) out.write(";\n\n");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return count[0];
    }

    private static int indexOf(List<SchemaInfo.Column> cols, String name) {
        for (int i = 0; i < cols.size(); i++) if (cols.get(i).name().equals(name)) return i;
        throw new IllegalStateException("No column " + name);
    }

    /** The schema version written in a data.sql header, if any (only the first lines are read). */
    public static Optional<String> versionOf(String head) {
        Matcher m = VERSION_LINE.matcher(head);
        return m.find() ? Optional.of(m.group(1)) : Optional.empty();
    }

    static String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    static String literal(String value) {
        return "'" + value.replace("'", "''") + "'";
    }
}
