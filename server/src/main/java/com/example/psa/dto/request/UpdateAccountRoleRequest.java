package com.example.psa.dto.request;

import com.example.psa.enums.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateAccountRoleRequest(@NotNull(message = "Choose a role.") Role role) {}
