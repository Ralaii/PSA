package com.example.psa.controller;

import com.example.psa.dto.response.backup.BackupInfoResponse;
import com.example.psa.dto.response.backup.RestoreResponse;
import com.example.psa.exception.BadRequestException;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.BackupService;
import com.example.psa.service.RestoreService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestParam;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/admin/backup")
@RequiredArgsConstructor
public class AdminBackupController {
    /** Typed by the Super Admin to confirm a restore. */
    static final String CONFIRM_WORD = "RESTORE";

    private final BackupService backupService;
    private final RestoreService restoreService;

    /** Largest backup ZIP a restore accepts (files included). */
    @Value("${app.backup.max-restore-bytes:2147483648}")
    private long maxRestoreBytes;

    @GetMapping
    public BackupInfoResponse info() {
        return backupService.info();
    }

    // POST: it writes an audit row, and the CSRF token keeps other sites from triggering it
    @PostMapping("/download")
    public ResponseEntity<Resource> download(@RequestParam(defaultValue = "true") boolean files,
                                             @AuthenticationPrincipal TokenClaims claims) throws IOException {
        BackupService.Backup backup = backupService.create(claims.userId(), files);
        InputStream in = new DeleteOnClose(backup.file());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .contentLength(backup.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(backup.fileName()).build().toString())
                .body(new InputStreamResource(in));
    }

    /**
     * Replaces everything with a backup. The ZIP is the raw request body (not a form upload), so a
     * backup with its files can be larger than the usual upload limit.
     */
    @PostMapping(value = "/restore", consumes = {"application/zip", "application/x-zip-compressed", "application/octet-stream"})
    @PreAuthorize("hasRole('SUPERADMIN')")
    public RestoreResponse restore(@RequestParam String confirm, HttpServletRequest request,
                                   @AuthenticationPrincipal TokenClaims claims) throws IOException {
        if (!CONFIRM_WORD.equals(confirm)) {
            throw new BadRequestException("Type " + CONFIRM_WORD + " to confirm the restore.");
        }
        Path upload = Files.createTempFile("psa-restore-", ".zip");
        try {
            try (InputStream in = request.getInputStream(); OutputStream out = Files.newOutputStream(upload)) {
                byte[] buf = new byte[64 * 1024];
                long total = 0;
                for (int n; (n = in.read(buf)) != -1; ) {
                    total += n;
                    if (total > maxRestoreBytes) {
                        throw new BadRequestException("The backup is larger than the " + (maxRestoreBytes >> 20)
                                + " MB a restore accepts.");
                    }
                    out.write(buf, 0, n);
                }
                if (total == 0) throw new BadRequestException("Choose a backup ZIP to restore.");
            }
            return restoreService.restore(claims.userId(), claims.username(), request.getRemoteAddr(), upload);
        } finally {
            Files.deleteIfExists(upload);
        }
    }

    /** Removes the temp file once the response has been sent. */
    private static final class DeleteOnClose extends FilterInputStream {
        private final Path file;

        DeleteOnClose(Path file) throws IOException {
            super(Files.newInputStream(file));
            this.file = file;
        }

        @Override
        public void close() throws IOException {
            try {
                super.close();
            } finally {
                Files.deleteIfExists(file);
            }
        }
    }
}
