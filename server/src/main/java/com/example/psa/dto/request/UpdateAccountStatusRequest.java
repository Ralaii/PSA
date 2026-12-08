package com.example.psa.dto.request;

import com.example.psa.enums.AccountStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateAccountStatusRequest(@NotNull(message = "Choose a status.") AccountStatus status) {}
