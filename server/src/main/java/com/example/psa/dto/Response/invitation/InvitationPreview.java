package com.example.psa.dto.response.invitation;

import com.example.psa.enums.Role;

import java.time.Instant;

/** What the /invite/:token page shows before the person fills in the form. */
public record InvitationPreview(String email, Role role, Instant expiresAt) {}
