package com.example.psa.dto.response.account;

import com.example.psa.enums.AccountStatus;
import com.example.psa.enums.Role;

import java.time.LocalDateTime;
import java.util.UUID;

/** A row in Settings > Accounts. self is true for the signed-in admin's own account. */
public record AccountResponse(
        UUID id,
        String username,
        String firstName,
        String lastName,
        String email,
        Role role,
        AccountStatus status,
        LocalDateTime createdAt,
        boolean self,
        boolean emailVerified
) {
    public AccountResponse withSelf(boolean self) {
        return new AccountResponse(id, username, firstName, lastName, email, role, status, createdAt, self, emailVerified);
    }
}
