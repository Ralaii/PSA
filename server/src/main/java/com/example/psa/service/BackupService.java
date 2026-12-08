package com.example.psa.service;

import com.example.psa.dto.response.dashboard.FileTotals;
import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.response.backup.BackupInfoResponse;
import com.example.psa.entity.AuditLogs;
import com.example.psa.repository.AuditLogRepository;
import com.example.psa.repository.DashboardRepository;
import com.example.psa.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Settings > Backup (ADMIN only): one ZIP with a CSV per database table and every stored file
 * that isn't in the Trash. It is an export for safekeeping; restoring is done by a developer.
 */
@Slf4j
@Service
@PreAuthorize("hasRole('ADMIN')")
public class BackupService {
    /** Tables left out: login sessions are short-lived secrets; Flyway's history is not data. */
    static final Set<String> SKIPPED_TABLES = Set.of("sessions", "flyway_schema_history");
    /** Columns left out, as "table.column": password hashes never leave the database. */
    static final Set<String> SKIPPED_COLUMNS = Set.of("users.password");
    static final String ENTITY_TYPE = "BACKUP";

    private final JdbcTemplate jdbc;
    private final FileStorage storage;
    private final AuditService auditService;
    private final AuditLogRepository auditLogRepository;
    private final DashboardRepository dashboardRepository;
    private final TransactionTemplate snapshot;

    public BackupService(JdbcTemplate jdbc, FileStorage storage, AuditService auditService,
                         AuditLogRepository auditLogRepository, DashboardRepository dashboardRepository,
                         PlatformTransactionManager txManager) {
        this.jdbc = jdbc;
        this.storage = storage;
        this.auditService = auditService;
        this.auditLogRepository = auditLogRepository;
        this.dashboardRepository = dashboardRepository;
        // one consistent view of every table, so the CSVs agree with each other
        this.snapshot = new TransactionTemplate(txManager);
        this.snapshot.setReadOnly(true);
        this.snapshot.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
    }

    public BackupInfoResponse info() {
        Optional<AuditLogs> last = auditLogRepository.findFirstByEntityTypeOrderByCreatedAtDesc(ENTITY_TYPE);
        FileTotals files = dashboardRepository.fileTotals();
        return new BackupInfoResponse(
                last.map(AuditLogs::getCreatedAt).orElse(null),
                last.map(AuditLogs::getActorUsername).orElse(null),
                files.files(),
                files.bytes());
    }

    /** Writes the backup to a temp file; the caller streams it and deletes it. */
    public Backup create(UUID actorUserId) throws IOException {
        Instant now = Instant.now();
        Path file = Files.createTempFile("psa-backup-", ".zip");
        Stats stats = new Stats();
        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(file)))) {
            List<Map<String, Object>> docs = snapshot.execute(tx -> {
                try {
                    writeTables(zip, stats);
                    return listStoredFiles();
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
            // outside the transaction: storage reads can be slow
            writeFiles(zip, docs, stats);
            writeReadme(zip, now, stats);
        } catch (RuntimeException | IOException e) {
            Files.deleteIfExists(file);
            throw e;
        }

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("tables", stats.tables);
        details.put("rows", stats.rows);
        details.put("files", stats.files);
        details.put("missingFiles", stats.missing.size());
        details.put("sizeBytes", Files.size(file));
        auditService.log(actorUserId, new AuditEntry(AuditAction.DOWNLOAD, ENTITY_TYPE, null, details));

        String name = "psa-backup-" + now.toString().substring(0, 10) + ".zip";
        return new Backup(file, name, Files.size(file));
    }

    public record Backup(Path file, String fileName, long sizeBytes) {}

    private static final class Stats {
        int tables;
        long rows;
        int files;
        final List<String> missing = new ArrayList<>();
    }

    // ---- tables ----

    private void writeTables(ZipOutputStream zip, Stats stats) throws IOException {
        List<String> tables = jdbc.queryForList("""
                select table_name from information_schema.tables
                where table_schema = current_schema() and table_type = 'BASE TABLE'
                order by table_name
                """, String.class);
        for (String table : tables) {
            if (SKIPPED_TABLES.contains(table)) continue;
            List<String> columns = jdbc.queryForList("""
                    select column_name from information_schema.columns
                    where table_schema = current_schema() and table_name = ?
                    order by ordinal_position
                    """, String.class, table).stream()
                    .filter(c -> !SKIPPED_COLUMNS.contains(table + "." + c))
                    .toList();
            if (columns.isEmpty()) continue;

            zip.putNextEntry(new ZipEntry("database/" + table + ".csv"));
            Writer out = new OutputStreamWriter(new NonClosing(zip), StandardCharsets.UTF_8);
            out.write('\uFEFF'); // so Excel reads the file as UTF-8
            writeCsvLine(out, columns);

            String sql = "select " + String.join(", ", columns.stream().map(BackupService::quote).toList())
                    + " from " + quote(table);
            long[] count = {0};
            jdbc.query(con -> {
                var ps = con.prepareStatement(sql, ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY);
                ps.setFetchSize(500); // stream big tables instead of loading them whole
                return ps;
            }, (ResultSet rs) -> {
                try {
                    List<String> values = new ArrayList<>(columns.size());
                    for (int i = 1; i <= columns.size(); i++) {
                        Object v = rs.getObject(i);
                        values.add(v == null ? "" : v.toString());
                    }
                    writeCsvLine(out, values);
                    count[0]++;
                } catch (IOException e) {
                    throw new SQLException(e);
                }
            });
            out.flush();
            zip.closeEntry();
            stats.tables++;
            stats.rows += count[0];
        }
    }

    private static String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private static void writeCsvLine(Writer out, List<String> values) throws IOException {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) out.write(',');
            String v = values.get(i);
            if (v.indexOf(',') >= 0 || v.indexOf('"') >= 0 || v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
                out.write('"');
                out.write(v.replace("\"", "\"\""));
                out.write('"');
            } else {
                out.write(v);
            }
        }
        out.write("\r\n");
    }

    // ---- stored files ----

    private List<Map<String, Object>> listStoredFiles() {
        return jdbc.queryForList("""
                select id, file_name, storage_path from documents
                where deleted_at is null and storage_path is not null
                order by uploaded_at, id
                """);
    }

    private void writeFiles(ZipOutputStream zip, List<Map<String, Object>> docs, Stats stats) throws IOException {
        for (Map<String, Object> d : docs) {
            String id = String.valueOf(d.get("id"));
            String key = (String) d.get("storage_path");
            String fileName = Objects.toString(d.get("file_name"), "file.pdf");
            byte[] data;
            try {
                data = storage.read(key);
            } catch (RuntimeException e) {
                log.warn("Backup: could not read stored file {} ({})", key, e.getMessage());
                stats.missing.add(id + "  " + fileName);
                continue;
            }
            // the id prefix keeps names unique and matches database/documents.csv
            zip.putNextEntry(new ZipEntry("files/" + id + "-" + safeName(fileName)));
            zip.write(data);
            zip.closeEntry();
            stats.files++;
        }
    }

    private static String safeName(String name) {
        String cleaned = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        return cleaned.isEmpty() ? "file.pdf" : cleaned;
    }

    private static void writeReadme(ZipOutputStream zip, Instant createdAt, Stats stats) throws IOException {
        StringBuilder sb = new StringBuilder()
                .append("PSA backup\r\n")
                .append("Created: ").append(createdAt).append(" (UTC)\r\n\r\n")
                .append("database/  one CSV per table (").append(stats.tables).append(" tables, ")
                .append(stats.rows).append(" rows). Password hashes and login sessions are left out.\r\n")
                .append("files/     ").append(stats.files)
                .append(" stored documents not in the Trash, named <document id>-<file name>.\r\n")
                .append("           The id matches the id column of database/documents.csv.\r\n");
        if (!stats.missing.isEmpty()) {
            sb.append("\r\nThese documents could not be read from storage and are not included:\r\n");
            stats.missing.forEach(m -> sb.append("  ").append(m).append("\r\n"));
        }
        zip.putNextEntry(new ZipEntry("README.txt"));
        zip.write(sb.toString().getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    /** Lets a Writer wrap the zip stream without closing it. */
    private static final class NonClosing extends FilterOutputStream {
        NonClosing(OutputStream out) { super(out); }
        @Override public void write(byte[] b, int off, int len) throws IOException { out.write(b, off, len); }
        @Override public void close() throws IOException { flush(); }
    }
}
