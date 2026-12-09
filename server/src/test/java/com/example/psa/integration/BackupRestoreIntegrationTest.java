package com.example.psa.integration;

import com.example.psa.entity.Position;
import com.example.psa.entity.User;
import com.example.psa.enums.Role;
import com.example.psa.repository.PositionRepository;
import com.example.psa.security.RlsContext;
import com.example.psa.storage.FileStorage;
import com.example.psa.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Backup ZIP contents, and a restore putting the data and files back exactly as they were. */
class BackupRestoreIntegrationTest extends IntegrationTest {
    @Autowired PositionRepository positionRepository;
    @Autowired JdbcTemplate jdbc;
    @Autowired FileStorage storage;

    private String addEmployee(Cookie as, String lastName) throws Exception {
        UUID positionId = RlsContext.asSystem(() -> {
            Position p = new Position();
            p.setName("Pos-" + UUID.randomUUID().toString().substring(0, 8));
            return positionRepository.save(p).getId();
        });
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String body = """
                {"firstName":"Rita","lastName":"%s","email":"%s@example.test","employeeNumber":"BK-%s",
                 "hireDate":"2025-01-06","contractEndDate":"2025-12-31","positionId":"%s"}
                """.formatted(lastName, tag, tag, positionId);
        String json = mvc.perform(post("/api/employees").cookie(as).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    private byte[] download(Cookie as, boolean files) throws Exception {
        return mvc.perform(post("/api/admin/backup/download").param("files", String.valueOf(files))
                        .cookie(as).with(csrf()).with(randomIp()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
    }

    private static Map<String, byte[]> unzip(byte[] zip) throws IOException {
        Map<String, byte[]> out = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) out.put(e.getName(), in.readAllBytes());
        }
        return out;
    }

    private static byte[] zip(Map<String, byte[]> entries) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bytes)) {
            for (var e : entries.entrySet()) {
                out.putNextEntry(new ZipEntry(e.getKey()));
                out.write(e.getValue());
                out.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    private static String text(Map<String, byte[]> entries, String name) {
        byte[] b = entries.get(name);
        assertNotNull(b, name + " is in the backup");
        return new String(b, StandardCharsets.UTF_8);
    }

    private org.springframework.test.web.servlet.ResultActions restore(Cookie as, byte[] zip, String confirm) throws Exception {
        return mvc.perform(post("/api/admin/backup/restore").param("confirm", confirm)
                .cookie(as).with(csrf()).with(randomIp())
                .contentType("application/zip").content(zip));
    }

    private boolean employeeExists(String id) {
        return Boolean.TRUE.equals(RlsContext.asSystem(() -> jdbc.queryForObject(
                "select exists(select 1 from employees where id = ?::uuid)", Boolean.class, id)));
    }

    @Test
    void backupIsReadable_andARestorePutsDataAndFilesBack() throws Exception {
        User sa = superAdmin();
        Cookie as = login(sa);
        String tag = "Bk" + UUID.randomUUID().toString().substring(0, 6);
        String keep = addEmployee(as, tag + "Keep");

        byte[] pdf = ("%PDF-1.7 backup test " + tag).getBytes(StandardCharsets.ISO_8859_1);
        mvc.perform(multipart("/api/document/documents").file(new MockMultipartFile("file", "Contract.pdf", "application/pdf", pdf))
                        .param("employeeId", keep).param("type", "CONTRACT")
                        .cookie(as).with(csrf()).with(randomIp()))
                .andExpect(status().is2xxSuccessful());
        String storagePath = RlsContext.asSystem(() -> jdbc.queryForObject("""
                select d.storage_path from documents d join employees e on e.people_id = d.people_id
                where e.id = ?::uuid""", String.class, keep));

        Map<String, byte[]> backup = unzip(download(as, true));
        // readable spreadsheets: names and words, no ids or hashes
        String employees = text(backup, "Spreadsheets/Employees.csv");
        assertTrue(employees.contains(tag + "Keep"), "the employee is listed by name");
        assertTrue(employees.contains("Jan 6, 2025"), "dates are written out");
        String accounts = text(backup, "Spreadsheets/Accounts.csv");
        assertTrue(accounts.contains(sa.getUsername()));
        assertFalse(accounts.contains(sa.getPassword()), "no password hashes in the spreadsheets");
        assertTrue(backup.keySet().stream().anyMatch(k -> k.startsWith("Files/") && k.contains(tag + "Keep")
                && k.endsWith("Contract.pdf")), "the file sits in the person's folder: " + backup.keySet());
        String dataSql = text(backup, "database/data.sql");
        assertTrue(dataSql.contains("-- schema-version: "));
        assertTrue(dataSql.contains(sa.getPassword()), "data.sql keeps the hash so accounts still sign in after a restore");
        assertTrue(text(backup, "README.txt").contains("KEEP THIS FILE PRIVATE"));
        byte[] backupZip = zip(backup);

        // changes after the backup, then lose the stored file
        String gone = addEmployee(as, tag + "Gone");
        storage.delete(storagePath);

        restore(as, backupZip, "RESTORE")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.files").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.missingFiles").value(0));

        assertTrue(employeeExists(keep), "data from the backup is back");
        assertFalse(employeeExists(gone), "data added after the backup is gone");
        assertArrayEquals(pdf, storage.read(storagePath), "the stored file is back");

        // the restored hash still works, and the restore is on record
        Cookie again = login(sa);
        mvc.perform(get("/api/employees/" + keep).cookie(again).with(randomIp())).andExpect(status().isOk());
        String action = RlsContext.asSystem(() -> jdbc.queryForObject(
                "select action from audit_logs where entity_type = 'BACKUP' order by created_at desc limit 1", String.class));
        assertEquals("RESTORE", action);

        // a second backup of the restored data has the same rows
        String again2 = text(unzip(download(again, false)), "database/data.sql");
        assertTrue(again2.contains(tag + "Keep"));
        assertFalse(again2.contains(tag + "Gone"));
    }

    @Test
    void aTamperedOrWrongBackup_isRefused_andNothingChanges() throws Exception {
        User sa = superAdmin();
        Cookie as = login(sa);
        String tag = "Bt" + UUID.randomUUID().toString().substring(0, 6);
        Map<String, byte[]> backup = unzip(download(as, false));
        String still = addEmployee(as, tag + "Still");

        Map<String, byte[]> tampered = new LinkedHashMap<>(backup);
        String sql = text(backup, "database/data.sql").replace("COMMIT;", "DROP TABLE employees;\nCOMMIT;");
        tampered.put("database/data.sql", sql.getBytes(StandardCharsets.UTF_8));
        restore(as, zip(tampered), "RESTORE")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Nothing was changed")));
        assertTrue(employeeExists(still), "a refused restore changes nothing");

        Map<String, byte[]> otherVersion = new LinkedHashMap<>(backup);
        otherVersion.put("database/data.sql", text(backup, "database/data.sql")
                .replaceFirst("-- schema-version: \\S+", "-- schema-version: 1").getBytes(StandardCharsets.UTF_8));
        restore(as, zip(otherVersion), "RESTORE")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("schema version 1")));

        restore(as, zip(Map.of("README.txt", new byte[]{1})), "RESTORE").andExpect(status().isBadRequest());
        restore(as, "not a zip".getBytes(StandardCharsets.UTF_8), "RESTORE").andExpect(status().isBadRequest());
        restore(as, zip(backup), "restore please").andExpect(status().isBadRequest());
        assertTrue(employeeExists(still));
    }

    @Test
    void onlyTheSuperAdminCanRestore() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        byte[] backup = download(admin, false);
        restore(admin, backup, "RESTORE").andExpect(status().isForbidden());
        Cookie hr = login(createUser(Role.HR));
        restore(hr, backup, "RESTORE").andExpect(status().isForbidden());
    }
}
