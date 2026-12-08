package com.example.psa.security;

import com.example.psa.security.JwtUtil.TokenClaims;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/** The signed-in user, read from the security context that JwtFilter fills. */
public final class CurrentUser {
    private CurrentUser() {}

    public static Optional<TokenClaims> claims() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof TokenClaims c) {
            return Optional.of(c);
        }
        return Optional.empty();
    }

    /** The username. Not auth.getName(): with a TokenClaims principal that is the record's toString(). */
    public static Optional<String> username() {
        return claims().map(TokenClaims::username);
    }
}
