package com.example.psa.dto.response.settings;

import com.example.psa.entity.CoeSettings;

import java.time.Instant;

public record CoeSettingsResponse(
        String signatoryName,
        String signatoryPosition,
        String signatoryDesignation,
        String officeName,
        String issuePlace,
        Instant updatedAt,
        String updatedBy
) {
    public static CoeSettingsResponse from(CoeSettings s) {
        return new CoeSettingsResponse(
                s.getSignatoryName(),
                s.getSignatoryPosition(),
                s.getSignatoryDesignation(),
                s.getOfficeName(),
                s.getIssuePlace(),
                s.getUpdatedAt(),
                s.getUpdatedBy()
        );
    }

    /** The COE can't be issued without someone to sign it. */
    public boolean hasSignatory() {
        return signatoryName != null && !signatoryName.isBlank()
                && signatoryPosition != null && !signatoryPosition.isBlank();
    }
}
