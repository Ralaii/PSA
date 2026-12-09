package com.example.psa.dto.response.invitation;

import com.example.psa.enums.Role;

import java.time.Instant;
import java.util.UUID;

/**
 * Returned once, right after creating: the only time the link is available.
 * emailed: the mail server accepted it. mailConfigured: email is set up at all, so
 * mailConfigured && !emailed means sending failed (see the backend log).
 */
public record CreatedInvitationResponse(UUID id, String email, Role role, Instant expiresAt,
                                        String link, boolean emailed, boolean mailConfigured) {}
