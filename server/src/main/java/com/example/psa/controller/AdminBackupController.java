package com.example.psa.controller;

import com.example.psa.dto.response.backup.BackupInfoResponse;
import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.service.BackupService;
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
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/admin/backup")
@RequiredArgsConstructor
public class AdminBackupController {
    private final BackupService backupService;

    @GetMapping
    public BackupInfoResponse info() {
        return backupService.info();
    }

    // POST: it writes an audit row, and the CSRF token keeps other sites from triggering it
    @PostMapping("/download")
    public ResponseEntity<Resource> download(@AuthenticationPrincipal TokenClaims claims) throws IOException {
        BackupService.Backup backup = backupService.create(claims.userId());
        InputStream in = new DeleteOnClose(backup.file());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .contentLength(backup.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(backup.fileName()).build().toString())
                .body(new InputStreamResource(in));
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
