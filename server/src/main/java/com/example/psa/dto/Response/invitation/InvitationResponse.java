package com.example.psa.dto.response.invitation;

import com.example.psa.entity.Invitation;
import com.example.psa.enums.Role;

import java.time.Instant;
import java.util.UUID;

/** An open invite in Settings > Accounts. The link isn't here: it is only shown when created. */
public record InvitationResponse(UUID id, String email, Role role, Instant createdAt, Instant expiresAt) {
    public static InvitationResponse from(Invitation i) {
        return new InvitationResponse(i.getId(), i.getEmail(), i.getRole(), i.getCreatedAt(), i.getExpiresAt());
    }
}
