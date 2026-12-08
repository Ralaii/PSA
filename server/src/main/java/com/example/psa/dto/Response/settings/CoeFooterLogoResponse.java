package com.example.psa.dto.response.settings;

import com.example.psa.entity.CoeFooterLogo;

import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

/** A footer-logo choice; `image` is a data URI so the UI can show it in an <img>. */
public record CoeFooterLogoResponse(
        UUID id,
        String name,
        String image,
        boolean isDefault,
        Instant createdAt,
        String createdBy
) {
    public static CoeFooterLogoResponse from(CoeFooterLogo l) {
        return new CoeFooterLogoResponse(
                l.getId(),
                l.getName(),
                dataUri(l),
                l.isDefault(),
                l.getCreatedAt(),
                l.getCreatedBy()
        );
    }

    public static String dataUri(CoeFooterLogo l) {
        return "data:" + l.getMimeType() + ";base64," + Base64.getEncoder().encodeToString(l.getData());
    }
}
