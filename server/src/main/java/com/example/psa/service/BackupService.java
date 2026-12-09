package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.backup.Csv;
import com.example.psa.backup.HrSpreadsheets;
import com.example.psa.backup.SchemaInfo;
import com.example.psa.backup.SqlDump;
import com.example.psa.dto.response.backup.BackupInfoResponse;
import com.example.psa.dto.response.dashboard.FileTotals;
import com.example.psa.entity.AuditLogs;
import com.example.psa.repository.AuditLogRepository;
import com.example.psa.repository.DashboardRepository;
import com.example.psa.storage.FileStorage;
import lombok.extern.slf4j.Slf4j;
import org.flywaydb.core.Flyway;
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
import java.time.Instant;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Settings > Backup (ADMIN only). One ZIP with:
 * <ul>
 *   <li>Spreadsheets/ readable CSVs for HR (employees, contracts, surveys, ...)</li>
 *   <li>Files/ every stored document not in the Trash, in a folder per person</li>
 *   <li>database/data.sql every row, for a restore ({@link RestoreService})</li>
 * </ul>
 * data.sql includes password hashes so restored accounts can still sign in: the ZIP must be kept private.
 */
@Slf4j
@Service
@PreAuthorize("hasRole('ADMIN')")
public class BackupService {
    static final String ENTITY_TYPE = "BACKUP";
    public static final String DATA_SQL = "database/data.sql";
    public static final String FILES_INDEX = "database/files.csv";
    static final String FILES_FOLDER = "Files/";

    private final JdbcTemplate jdbc;
    private final FileStorage storage;
    private final AuditService auditService;
    private final AuditLogRepository auditLogRepository;
    private final DashboardRepository dashboardRepository;
    private final Flyway flyway;
    private final TransactionTemplate snapshot;

    public BackupService(JdbcTemplate jdbc, FileStorage storage, AuditService auditService,
                         AuditLogRepository auditLogRepository, DashboardRepository dashboardRepository,
                         Flyway flyway, PlatformTransactionManager txManager) {
        this.jdbc = jdbc;
        this.storage = storage;
        this.auditService = auditService;
        this.auditLogRepository = auditLogRepository;
        this.dashboardRepository = dashboardRepository;
        this.flyway = flyway;
        // one consistent view of every table, so the spreadsheets and data.sql agree with each other
        this.snapshot = new TransactionTemplate(txManager);
        this.snapshot.setReadOnly(true);
        this.snapshot.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
    }

    public BackupInfoResponse info() {
        Optional<AuditLogs> last = auditLogRepository.findFirstByEntityTypeAndActionOrderByCreatedAtDesc(
                ENTITY_TYPE, AuditAction.DOWNLOAD.name());
        Optional<AuditLogs> restore = auditLogRepository.findFirstByEntityTypeAndActionOrderByCreatedAtDesc(
                ENTITY_TYPE, AuditAction.RESTORE.name());
        FileTotals files = dashboardRepository.fileTotals();
        return new BackupInfoResponse(
                last.map(AuditLogs::getCreatedAt).orElse(null),
                last.map(AuditLogs::getActorUsername).orElse(null),
                files.files(),
                files.bytes(),
                restore.map(AuditLogs::getCreatedAt).orElse(null),
                restore.map(AuditLogs::getActorUsername).orElse(null));
    }

    /** The schema version the database is migrated to, e.g. "25". */
    public String schemaVersion() {
        var current = flyway.info().current();
        if (current == null || current.getVersion() == null) throw new IllegalStateException("The database has no schema version.");
        return current.getVersion().getVersion();
    }

    /**
     * Writes the backup to a temp file; the caller streams it and deletes it.
     * @param includeFiles false for a quick data-only copy (no Files/ folder), e.g. right before a restore
     */
    public Backup create(UUID actorUserId, boolean includeFiles) throws IOException {
        Instant now = Instant.now();
        String version = schemaVersion();
        Path file = Files.createTempFile("psa-backup-", ".zip");
        Stats stats = new Stats();
        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(file)))) {
            List<StoredFile> docs = snapshot.execute(tx -> {
                try {
                    List<StoredFile> listed = includeFiles ? listStoredFiles() : List.of();
                    Map<String, String> paths = new HashMap<>();
                    listed.forEach(d -> paths.put(d.id(), d.zipPath()));
                    stats.sheets = HrSpreadsheets.write(jdbc, zip, paths);

                    zip.putNextEntry(new ZipEntry(DATA_SQL));
                    Writer out = new OutputStreamWriter(new NonClosing(zip), StandardCharsets.UTF_8);
                    SqlDump.Stats dump = SqlDump.write(jdbc, SchemaInfo.load(jdbc), version, now, out);
                    zip.closeEntry();
                    stats.tables = dump.tables();
                    stats.rows = dump.rows();
                    return listed;
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
            // outside the transaction: storage reads can be slow
            writeFiles(zip, docs, stats);
            writeReadme(zip, now, version, includeFiles, stats);
        } catch (RuntimeException | IOException e) {
            Files.deleteIfExists(file);
            throw e;
        }

        // strings only: a number read back from jsonb compares unequal and Hibernate would try to
        // update the row, which the append-only audit log refuses
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("tables", String.valueOf(stats.tables));
        details.put("rows", String.valueOf(stats.rows));
        details.put("files", String.valueOf(stats.files));
        details.put("missingFiles", String.valueOf(stats.missing.size()));
        details.put("sizeBytes", String.valueOf(Files.size(file)));
        details.put("schemaVersion", version);
        if (!includeFiles) details.put("dataOnly", "true");
        auditService.log(actorUserId, new AuditEntry(AuditAction.DOWNLOAD, ENTITY_TYPE, null, details));

        String stamp = now.toString().substring(0, 10);
        String name = includeFiles ? "psa-backup-" + stamp + ".zip" : "psa-backup-" + stamp + "-data-only.zip";
        return new Backup(file, name, Files.size(file));
    }

    public record Backup(Path file, String fileName, long sizeBytes) {}

    private static final class Stats {
        int sheets;
        int tables;
        long rows;
        int files;
        final List<String> missing = new ArrayList<>();
    }

    // ---- stored files ----

    /** One document to copy into Files/, under a folder named after its owner. */
    private record StoredFile(String id, String storagePath, String fileName, String zipPath) {}

    private List<StoredFile> listStoredFiles() {
        Set<String> used = new HashSet<>();
        return jdbc.query("""
                select d.id::text as id, d.file_name, d.storage_path, d.application_id is not null as applicant,
                       emp.employee_number, p.last_name, p.first_name
                from documents d
                left join people p on p.id = d.people_id
                left join lateral (select e.employee_number from employees e where e.people_id = d.people_id limit 1) emp on true
                where d.deleted_at is null and d.storage_path is not null
                order by d.uploaded_at, d.id
                """, (rs, i) -> {
            String fileName = Objects.toString(rs.getString("file_name"), "file.pdf");
            String person = joinName(rs.getString("last_name"), rs.getString("first_name"));
            String number = rs.getString("employee_number");
            String folder;
            if (number != null) folder = safeName(number + " " + person);
            else if (person.isEmpty()) folder = "Other";
            else folder = "Applicants/" + safeName(person);
            String path = unique(used, FILES_FOLDER + folder + "/", safeName(fileName));
            return new StoredFile(rs.getString("id"), rs.getString("storage_path"), fileName, path);
        });
    }

    private static String joinName(String last, String first) {
        String l = last == null ? "" : last.trim();
        String f = first == null ? "" : first.trim();
        if (l.isEmpty()) return f;
        return f.isEmpty() ? l : l + ", " + f;
    }

    /** "Contract.pdf", then "Contract (2).pdf" for a second file with the same name in the folder. */
    private static String unique(Set<String> used, String folder, String name) {
        String candidate = folder + name;
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        for (int n = 2; !used.add(candidate.toLowerCase(Locale.ROOT)); n++) {
            candidate = folder + base + " (" + n + ")" + ext;
        }
        return candidate;
    }

    private void writeFiles(ZipOutputStream zip, List<StoredFile> docs, Stats stats) throws IOException {
        StringWriter index = new StringWriter();
        Csv.line(index, List.of("document_id", "path"));
        for (StoredFile d : docs) {
            byte[] data;
            try {
                data = storage.read(d.storagePath());
            } catch (RuntimeException e) {
                log.warn("Backup: could not read stored file {} ({})", d.storagePath(), e.getMessage());
                stats.missing.add(d.zipPath());
                continue;
            }
            zip.putNextEntry(new ZipEntry(d.zipPath()));
            zip.write(data);
            zip.closeEntry();
            Csv.line(index, List.of(d.id(), d.zipPath()));
            stats.files++;
        }
        // which file belongs to which document row, for a restore
        zip.putNextEntry(new ZipEntry(FILES_INDEX));
        zip.write(index.toString().getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String safeName(String name) {
        String cleaned = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        return cleaned.isEmpty() ? "file" : cleaned;
    }

    private static void writeReadme(ZipOutputStream zip, Instant createdAt, String version, boolean includeFiles,
                                    Stats stats) throws IOException {
        StringBuilder sb = new StringBuilder()
                .append("PSA backup").append(includeFiles ? "" : " (data only, no files)").append("\r\n")
                .append("Created: ").append(createdAt).append(" (UTC)\r\n")
                .append("Schema version: ").append(version).append("\r\n\r\n")
                .append("KEEP THIS FILE PRIVATE. It holds every employee's personal details and the\r\n")
                .append("password hashes of every account.\r\n\r\n")
                .append("Spreadsheets/   ").append(stats.sheets)
                .append(" CSV files to open in Excel: employees, contracts, surveys, survey members,\r\n")
                .append("                COE requests, files, positions, branches, accounts and the audit log.\r\n")
                .append("                They are a readable copy only; they aren't used to restore.\r\n");
        if (includeFiles) {
            sb.append("Files/          ").append(stats.files)
                    .append(" stored documents not in the Trash, in a folder per person\r\n")
                    .append("                (\"<Employee No.> <Last name>, <First name>\"; applicants under Applicants/).\r\n");
        }
        sb.append("database/       data.sql: every row of ").append(stats.tables).append(" tables (")
                .append(stats.rows).append(" rows), used to restore.\r\n")
                .append("                files.csv: which file in Files/ belongs to which document.\r\n\r\n")
                .append("To restore: Settings > Backup > Restore (Super Admin only). It replaces everything\r\n")
                .append("in the system with this backup and signs everyone out. The app must be on the same\r\n")
                .append("schema version (").append(version).append(").\r\n");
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
