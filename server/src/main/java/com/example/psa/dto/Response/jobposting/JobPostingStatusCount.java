package com.example.psa.dto.response.jobposting;

import com.example.psa.enums.ApplicationStatus;

import java.io.Serializable;

public record JobPostingStatusCount(
        ApplicationStatus status,
        Long total
) implements Serializable {}