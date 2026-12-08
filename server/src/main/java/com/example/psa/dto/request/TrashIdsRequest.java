package com.example.psa.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record TrashIdsRequest(
        @NotEmpty(message = "Select at least one item")
        @Size(max = 100, message = "Select at most 100 items at a time")
        List<UUID> ids
) {}
