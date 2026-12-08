package com.example.psa.dto.response.jobposting;

import com.example.psa.enums.ApplicationStatus;

import java.time.Instant;
import java.util.UUID;

public record ApplicantResponse(
        UUID applicationId,
        UUID peopleId,
        String fullName,
        String email,
        ApplicationStatus status,
        boolean previouslyEmployed,
        Instant submittedAt,
        String reviewedBy,
        Instant updatedAt
) {}