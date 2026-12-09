package com.example.psa.backup;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.*;

/**
 * The app's tables as the database describes them: columns, primary keys and foreign keys,
 * and an insert order where every parent table comes before the tables pointing at it.
 */
public final class SchemaInfo {
    /** Never dumped or restored: Flyway's own bookkeeping. */
    public static final Set<String> SKIPPED_TABLES = Set.of("flyway_schema_history");
    /** Not dumped (short-lived sign-in sessions); emptied by a restore, which signs everyone out. */
    public static final Set<String> CLEARED_TABLES = Set.of("sessions");

    public record Column(String name, boolean nullable, boolean generated, boolean identityAlways, boolean sequence) {}

    public record ForeignKey(String table, List<String> columns, String parent) {}

    public record Table(String name, List<Column> columns, List<String> primaryKey) {
        public Optional<Column> column(String name) {
            return columns.stream().filter(c -> c.name().equals(name)).findFirst();
        }

        /** Columns a dump writes and a restore fills: generated ones are computed by the database. */
        public List<Column> dataColumns() {
            return columns.stream().filter(c -> !c.generated()).toList();
        }
    }

    private final Map<String, Table> tables;
    private final List<ForeignKey> foreignKeys;

    private SchemaInfo(Map<String, Table> tables, List<ForeignKey> foreignKeys) {
        this.tables = tables;
        this.foreignKeys = foreignKeys;
    }

    public static SchemaInfo load(JdbcTemplate jdbc) {
        Map<String, Table> tables = new LinkedHashMap<>();
        List<String> names = jdbc.queryForList("""
                select table_name from information_schema.tables
                where table_schema = current_schema() and table_type = 'BASE TABLE'
                order by table_name
                """, String.class);
        for (String t : names) {
            if (SKIPPED_TABLES.contains(t)) continue;
            List<Column> columns = jdbc.query("""
                    select column_name, is_nullable, is_generated, identity_generation, column_default
                    from information_schema.columns
                    where table_schema = current_schema() and table_name = ?
                    order by ordinal_position
                    """, (rs, i) -> {
                String def = rs.getString("column_default");
                String identity = rs.getString("identity_generation");
                return new Column(
                        rs.getString("column_name"),
                        "YES".equals(rs.getString("is_nullable")),
                        "ALWAYS".equals(rs.getString("is_generated")),
                        "ALWAYS".equals(identity),
                        identity != null || (def != null && def.startsWith("nextval(")));
            }, t);
            List<String> pk = jdbc.queryForList("""
                    select a.attname
                    from pg_constraint c
                    join lateral unnest(c.conkey) with ordinality k(attnum, n) on true
                    join pg_attribute a on a.attrelid = c.conrelid and a.attnum = k.attnum
                    where c.contype = 'p' and c.conrelid = to_regclass(quote_ident(?::text))
                    order by k.n
                    """, String.class, t);
            tables.put(t, new Table(t, columns, pk));
        }

        List<ForeignKey> fks = new ArrayList<>();
        jdbc.query("""
                select c.conname, cl.relname as child, pl.relname as parent,
                       array_to_string(array(
                           select a.attname from unnest(c.conkey) with ordinality k(attnum, n)
                           join pg_attribute a on a.attrelid = c.conrelid and a.attnum = k.attnum
                           order by k.n), ',') as cols
                from pg_constraint c
                join pg_class cl on cl.oid = c.conrelid
                join pg_class pl on pl.oid = c.confrelid
                join pg_namespace ns on ns.oid = cl.relnamespace
                where c.contype = 'f' and ns.nspname = current_schema()
                order by c.conname
                """, rs -> {
            String child = rs.getString("child");
            String parent = rs.getString("parent");
            if (tables.containsKey(child) && tables.containsKey(parent)) {
                fks.add(new ForeignKey(child, List.of(rs.getString("cols").split(",")), parent));
            }
        });
        return new SchemaInfo(tables, fks);
    }

    public Collection<Table> tables() {
        return tables.values();
    }

    public Optional<Table> table(String name) {
        return Optional.ofNullable(tables.get(name));
    }

    /**
     * Tables parents-first, and per table the foreign-key columns that have to be filled in
     * afterwards (a table pointing at itself, or a loop between tables): those are inserted
     * empty and set with an UPDATE once every row exists.
     */
    public InsertPlan insertPlan() {
        Map<String, Set<String>> deferred = new LinkedHashMap<>();
        Map<String, List<ForeignKey>> pending = new LinkedHashMap<>();
        for (String t : tables.keySet()) pending.put(t, new ArrayList<>());
        for (ForeignKey fk : foreignKeys) {
            if (fk.table().equals(fk.parent())) {
                defer(deferred, fk);
            } else {
                pending.get(fk.table()).add(fk);
            }
        }

        List<String> order = new ArrayList<>();
        Set<String> placed = new HashSet<>();
        while (order.size() < tables.size()) {
            String next = null;
            for (var e : pending.entrySet()) {
                if (placed.contains(e.getKey())) continue;
                if (e.getValue().stream().allMatch(fk -> placed.contains(fk.parent()))) {
                    next = e.getKey();
                    break;
                }
            }
            if (next == null) {
                // a loop: take the table with the fewest missing parents and fill those columns later
                next = pending.entrySet().stream()
                        .filter(e -> !placed.contains(e.getKey()))
                        .min(Comparator.comparingLong(e -> e.getValue().stream()
                                .filter(fk -> !placed.contains(fk.parent())).count()))
                        .orElseThrow().getKey();
                for (ForeignKey fk : pending.get(next)) {
                    if (!placed.contains(fk.parent())) defer(deferred, fk);
                }
            }
            order.add(next);
            placed.add(next);
        }
        return new InsertPlan(order, deferred);
    }

    private void defer(Map<String, Set<String>> deferred, ForeignKey fk) {
        Table t = tables.get(fk.table());
        for (String col : fk.columns()) {
            boolean nullable = t.column(col).map(Column::nullable).orElse(false);
            if (!nullable || t.primaryKey().isEmpty()) {
                throw new IllegalStateException("Can't order " + fk.table() + "." + col
                        + " for the backup: it points back at an earlier table and can't be left empty.");
            }
            deferred.computeIfAbsent(fk.table(), k -> new LinkedHashSet<>()).add(col);
        }
    }

    public record InsertPlan(List<String> order, Map<String, Set<String>> deferred) {
        public Set<String> deferredFor(String table) {
            return deferred.getOrDefault(table, Set.of());
        }
    }
}
