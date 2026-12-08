package com.example.psa.dto.response.backup;

import java.time.Instant;

/** Settings > Backup: what a download will contain, and when one was last taken. */
public record BackupInfoResponse(
        Instant lastBackupAt,
        String lastBackupBy,
        long documents,
        long documentsBytes
) {}
