package com.example.psa.dto.request;

import com.example.psa.entity.CoeSettings;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Replaces the whole COE signatory block. */
public record UpdateCoeSettingsRequest(
        @NotBlank(message = "Signatory name is required")
        @Size(max = 150)
        String signatoryName,

        @NotBlank(message = "Position title is required")
        @Size(max = 150)
        String signatoryPosition,

        /* e.g. Officer-in-Charge; empty when the signatory is the permanent head. */
        @Size(max = 150)
        String signatoryDesignation,

        @NotBlank(message = "Office name is required")
        @Size(max = 255)
        String officeName,

        @NotBlank(message = "Place of issue is required")
        @Size(max = 100)
        String issuePlace
) {
    public void applyTo(CoeSettings s) {
        s.setSignatoryName(clean(signatoryName));
        s.setSignatoryPosition(clean(signatoryPosition));
        s.setSignatoryDesignation(clean(signatoryDesignation));
        s.setOfficeName(clean(officeName));
        s.setIssuePlace(clean(issuePlace));
    }

    private static String clean(String v) {
        if (v == null) return null;
        String t = v.trim().replaceAll("\\s+", " ");
        return t.isEmpty() ? null : t;
    }
}
