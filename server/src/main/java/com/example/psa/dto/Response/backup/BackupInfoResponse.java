package com.example.psa.dto.response.backup;

import java.time.Instant;

/** Settings > Backup: what a download will contain, when one was last taken, and the last restore. */
public record BackupInfoResponse(
        Instant lastBackupAt,
        String lastBackupBy,
        long documents,
        long documentsBytes,
        Instant lastRestoreAt,
        String lastRestoreBy
) {}
