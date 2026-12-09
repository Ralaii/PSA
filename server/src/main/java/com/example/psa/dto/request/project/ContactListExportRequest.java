package com.example.psa.dto.request.project;

import jakarta.validation.constraints.NotNull;

/** A survey contact list about to be downloaded or printed, for the audit log. */
public record ContactListExportRequest(@NotNull Format format, boolean includeFormer) {
    public enum Format { EXCEL, PRINT }
}
