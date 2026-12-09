package com.example.psa.dto.request.contract;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record LinkContractFileRequest(@NotNull(message = "Choose a file.") UUID documentId) {
}
