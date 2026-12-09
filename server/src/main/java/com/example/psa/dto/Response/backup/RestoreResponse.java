package com.example.psa.dto.response.backup;

/** What a restore loaded. Everyone, the person restoring included, is signed out afterwards. */
public record RestoreResponse(
        String schemaVersion,
        int tables,
        long rows,
        int files,
        int missingFiles
) {}
