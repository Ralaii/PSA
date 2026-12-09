package com.example.psa.service;

import com.example.psa.backup.SchemaInfo;
import com.example.psa.backup.SqlDump;
import com.example.psa.backup.SqlDumpReader;
import com.example.psa.dto.response.backup.RestoreResponse;
import com.example.psa.exception.BadRequestException;
import com.example.psa.storage.FileStorage;
import lombok.extern.slf4j.Slf4j;
import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Settings > Backup > Restore (Super Admin only): replaces every table with a backup's data.sql
 * and puts its files back in storage.
 * <p>
 * It connects as the owner of the tables (Flyway's login), which can empty them and isn't limited
 * by Row Level Security. Everything runs in one transaction: a bad file changes nothing. data.sql
 * isn't run as SQL; {@link SqlDumpReader} only accepts plain INSERTs and UPDATEs of known tables
 * and columns, and their values are sent as parameters.
 */
@Slf4j
@Service
@PreAuthorize("hasRole('SUPERADMIN')")
public class RestoreService {
    private static final int HEADER_BYTES = 4096;

    private final Flyway flyway;
    private final BackupService backupService;
    private final FileStorage storage;
    private final RedisCache redisCache;
    private final ObjectMapper objectMapper;

    public RestoreService(Flyway flyway, BackupService backupService, FileStorage storage, RedisCache redisCache,
                          ObjectMapper objectMapper) {
        this.flyway = flyway;
        this.backupService = backupService;
        this.storage = storage;
        this.redisCache = redisCache;
        this.objectMapper = objectMapper;
    }

    public RestoreResponse restore(UUID actorUserId, String actorUsername, String ip, Path zipFile) {
        try (ZipFile zip = open(zipFile)) {
            ZipEntry dataSql = zip.getEntry(BackupService.DATA_SQL);
            if (dataSql == null) {
                throw new BadRequestException("This isn't a PSA backup: it has no " + BackupService.DATA_SQL
                        + ". Backups made before restore was added can't be restored here.");
            }
            String version = readVersion(zip, dataSql);
            String current = backupService.schemaVersion();
            if (!current.equals(version)) {
                throw new BadRequestException("This backup is from schema version " + version + " but the system is on "
                        + current + ". Only a backup from the same version can be restored.");
            }

            Loaded loaded;
            try (Connection con = flyway.getConfiguration().getDataSource().getConnection()) {
                loaded = load(con, zip, dataSql, actorUserId, actorUsername, ip, version);
                int[] files = restoreFiles(con, zip);
                redisCache.evictEverything();
                log.warn("Backup restored by {}: {} tables, {} rows, {} files ({} missing)",
                        actorUsername, loaded.tables, loaded.rows, files[0], files[1]);
                return new RestoreResponse(version, loaded.tables, loaded.rows, files[0], files[1]);
            }
        } catch (IOException e) {
            throw new BadRequestException("The backup file couldn't be read: " + e.getMessage());
        } catch (SQLException e) {
            throw new IllegalStateException("Couldn't connect to the database to restore.", e);
        }
    }

    private static ZipFile open(Path file) {
        try {
            return new ZipFile(file.toFile());
        } catch (IOException e) {
            throw new BadRequestException("That file isn't a ZIP backup.");
        }
    }

    private static String readVersion(ZipFile zip, ZipEntry dataSql) throws IOException {
        try (InputStream in = zip.getInputStream(dataSql)) {
            String head = new String(in.readNBytes(HEADER_BYTES), StandardCharsets.UTF_8);
            return SqlDump.versionOf(head)
                    .orElseThrow(() -> new BadRequestException("data.sql has no schema version line."));
        }
    }

    private record Loaded(int tables, long rows) {}

    /** Empties every table and loads data.sql, all in one transaction. */
    private Loaded load(Connection con, ZipFile zip, ZipEntry dataSql, UUID actorUserId, String actorUsername,
                        String ip, String version) throws SQLException, IOException {
        con.setAutoCommit(false);
        JdbcTemplate jdbc = new JdbcTemplate(new SingleConnectionDataSource(con, true));
        try {
            SchemaInfo schema = SchemaInfo.load(jdbc);
            List<String> names = schema.tables().stream().map(SchemaInfo.Table::name).toList();
            jdbc.execute("TRUNCATE TABLE " + String.join(", ", names.stream().map(RestoreService::quote).toList())
                    + " RESTART IDENTITY CASCADE");

            Map<String, PreparedStatement> statements = new HashMap<>();
            Set<String> tablesLoaded = new HashSet<>();
            long[] rows = {0};
            try (Reader in = new BufferedReader(new InputStreamReader(zip.getInputStream(dataSql), StandardCharsets.UTF_8))) {
                SqlDumpReader.read(in, cmd -> {
                    try {
                        switch (cmd) {
                            case SqlDumpReader.Insert ins -> {
                                rows[0] += insert(con, schema, statements, ins);
                                tablesLoaded.add(ins.table());
                            }
                            case SqlDumpReader.Update up -> update(con, schema, up);
                        }
                    } catch (SQLException e) {
                        throw new RestoreFailed(cmd, e);
                    }
                });
            } finally {
                for (PreparedStatement ps : statements.values()) ps.close();
            }

            resetSequences(jdbc, schema);
            audit(jdbc, actorUserId, actorUsername, ip, version, tablesLoaded.size(), rows[0]);
            con.commit();
            return new Loaded(tablesLoaded.size(), rows[0]);
        } catch (SqlDumpReader.FormatException e) {
            con.rollback();
            throw new BadRequestException("The backup's data.sql isn't in the expected format. Nothing was changed. " + e.getMessage());
        } catch (RestoreFailed e) {
            con.rollback();
            throw new BadRequestException("The backup couldn't be loaded into " + e.table + ". Nothing was changed. "
                    + e.getCause().getMessage());
        } catch (RuntimeException | SQLException | IOException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    }

    private static final class RestoreFailed extends RuntimeException {
        final String table;

        RestoreFailed(SqlDumpReader.Command cmd, SQLException cause) {
            super(cause);
            this.table = switch (cmd) {
                case SqlDumpReader.Insert i -> i.table();
                case SqlDumpReader.Update u -> u.table();
            };
        }
    }

    private static SchemaInfo.Table table(SchemaInfo schema, String name) {
        if (SchemaInfo.CLEARED_TABLES.contains(name)) {
            throw new SqlDumpReader.FormatException("rows for " + name + " aren't restored.");
        }
        return schema.table(name).orElseThrow(() -> new SqlDumpReader.FormatException("unknown table " + name + "."));
    }

    private static void checkColumns(SchemaInfo.Table table, List<String> columns) {
        Set<String> seen = new HashSet<>();
        for (String c : columns) {
            SchemaInfo.Column col = table.column(c).orElseThrow(() ->
                    new SqlDumpReader.FormatException("unknown column " + table.name() + "." + c + "."));
            if (col.generated()) throw new SqlDumpReader.FormatException(table.name() + "." + c + " is computed by the database.");
            if (!seen.add(c)) throw new SqlDumpReader.FormatException(table.name() + "." + c + " is listed twice.");
        }
    }

    private static int insert(Connection con, SchemaInfo schema, Map<String, PreparedStatement> statements,
                              SqlDumpReader.Insert ins) throws SQLException {
        SchemaInfo.Table table = table(schema, ins.table());
        checkColumns(table, ins.columns());
        String sql = "INSERT INTO " + quote(table.name()) + " ("
                + String.join(", ", ins.columns().stream().map(RestoreService::quote).toList()) + ")"
                + (ins.overriding() ? " OVERRIDING SYSTEM VALUE" : "")
                + " VALUES (" + String.join(", ", Collections.nCopies(ins.columns().size(), "?")) + ")";
        PreparedStatement ps = statements.get(sql);
        if (ps == null) {
            ps = con.prepareStatement(sql);
            statements.put(sql, ps);
        }
        for (List<String> row : ins.rows()) {
            bind(ps, row, 1);
            ps.addBatch();
        }
        ps.executeBatch();
        return ins.rows().size();
    }

    private static void update(Connection con, SchemaInfo schema, SqlDumpReader.Update up) throws SQLException {
        SchemaInfo.Table table = table(schema, up.table());
        checkColumns(table, up.setColumns());
        checkColumns(table, up.keyColumns());
        if (!new HashSet<>(up.keyColumns()).equals(new HashSet<>(table.primaryKey()))) {
            throw new SqlDumpReader.FormatException("an UPDATE of " + table.name() + " must name its whole primary key.");
        }
        String sql = "UPDATE " + quote(table.name()) + " SET "
                + String.join(", ", up.setColumns().stream().map(c -> quote(c) + " = ?").toList())
                + " WHERE " + String.join(" AND ", up.keyColumns().stream().map(c -> quote(c) + " = ?").toList());
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            int next = bind(ps, up.setValues(), 1);
            bind(ps, up.keyValues(), next);
            if (ps.executeUpdate() != 1) {
                throw new SqlDumpReader.FormatException("an UPDATE of " + table.name() + " matched no row.");
            }
        }
    }

    /** Values go as untyped text: Postgres reads each one as its column's type (uuid, date, jsonb, ...). */
    private static int bind(PreparedStatement ps, List<String> values, int start) throws SQLException {
        int i = start;
        for (String v : values) {
            if (v == null) ps.setNull(i, Types.OTHER);
            else ps.setObject(i, v, Types.OTHER);
            i++;
        }
        return i;
    }

    private static void resetSequences(JdbcTemplate jdbc, SchemaInfo schema) {
        for (SchemaInfo.Table t : schema.tables()) {
            for (SchemaInfo.Column c : t.columns()) {
                if (!c.sequence()) continue;
                jdbc.queryForObject("SELECT setval(pg_get_serial_sequence(?, ?), coalesce((SELECT max("
                        + quote(c.name()) + ") FROM " + quote(t.name()) + "), 0) + 1, false)",
                        Long.class, quote(t.name()), c.name());
            }
        }
    }

    /** Written into the restored audit log, so the restore itself is on record. */
    private void audit(JdbcTemplate jdbc, UUID actorUserId, String actorUsername, String ip, String version,
                       int tables, long rows) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("schemaVersion", version);
        details.put("tables", String.valueOf(tables));
        details.put("rows", String.valueOf(rows));
        jdbc.update("""
                INSERT INTO audit_logs (id, actor_user_id, actor_username, action, entity_type, entity_id, changes, ip_address, created_at)
                VALUES (?, (SELECT id FROM users WHERE id = ?), ?, 'RESTORE', 'BACKUP', NULL, ?::jsonb, ?, ?)
                """, UUID.randomUUID(), actorUserId, actorUsername, objectMapper.writeValueAsString(details), ip,
                Timestamp.from(Instant.now()));
    }

    /** Puts each backed-up file back at its document's storage path. Returns {restored, missing}. */
    private int[] restoreFiles(Connection con, ZipFile zip) throws IOException, SQLException {
        ZipEntry index = zip.getEntry(BackupService.FILES_INDEX);
        if (index == null) return new int[]{0, 0};
        JdbcTemplate jdbc = new JdbcTemplate(new SingleConnectionDataSource(con, true));
        int restored = 0, missing = 0;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(zip.getInputStream(index), StandardCharsets.UTF_8))) {
            String line = in.readLine(); // header
            while ((line = in.readLine()) != null) {
                if (line.isBlank()) continue;
                List<String> cells = parseCsvLine(line);
                if (cells.size() < 2) continue;
                UUID docId;
                try {
                    docId = UUID.fromString(cells.get(0));
                } catch (IllegalArgumentException e) {
                    continue;
                }
                ZipEntry entry = zip.getEntry(cells.get(1));
                List<Map<String, Object>> doc = jdbc.queryForList(
                        "SELECT storage_path, content_type FROM documents WHERE id = ?", docId);
                if (entry == null || doc.isEmpty() || doc.get(0).get("storage_path") == null) {
                    missing++;
                    continue;
                }
                try (InputStream data = zip.getInputStream(entry)) {
                    storage.save((String) doc.get(0).get("storage_path"), data.readAllBytes(),
                            Objects.toString(doc.get(0).get("content_type"), "application/pdf"));
                    restored++;
                } catch (RuntimeException e) {
                    log.warn("Restore: could not store {} ({})", cells.get(1), e.getMessage());
                    missing++;
                }
            }
        }
        return new int[]{restored, missing};
    }

    /** One line of files.csv (no line breaks inside values: ids and paths). */
    static List<String> parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (quoted) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                    else quoted = false;
                } else cur.append(ch);
            } else if (ch == '"') quoted = true;
            else if (ch == ',') { out.add(cur.toString()); cur.setLength(0); }
            else cur.append(ch);
        }
        out.add(cur.toString());
        return out;
    }

    private static String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
