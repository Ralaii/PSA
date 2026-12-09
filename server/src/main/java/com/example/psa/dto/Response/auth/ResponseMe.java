package com.example.psa.dto.response.auth;

import com.example.psa.entity.User;
import com.example.psa.enums.Role;
import com.example.psa.security.JwtUtil.TokenClaims;

import java.util.UUID;

public record ResponseMe(
        UUID id,
        String name,
        Role role,
        String username
) {
        public static ResponseMe from(TokenClaims claims, String name) {
            return new ResponseMe(claims.userId(), name, claims.role(), claims.username());
        }

        public static ResponseMe from(User user, String name) {
            return new ResponseMe(user.getId(), name, user.getRole(), user.getUsername());
        }
}
