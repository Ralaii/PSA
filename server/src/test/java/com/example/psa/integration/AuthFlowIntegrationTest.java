package com.example.psa.integration;

import com.example.psa.entity.User;
import com.example.psa.enums.AccountStatus;
import com.example.psa.enums.Role;
import com.example.psa.security.AuthCookieFactory;
import com.example.psa.security.JwtUtil;
import com.example.psa.support.IntegrationTest;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthFlowIntegrationTest extends IntegrationTest {

    @Autowired JwtUtil jwtUtil;

    @Value("${jwt.secret}") String jwtSecret;

    @Test
    void login_me_logout_thenTheOldCookieIsRejected() throws Exception {
        User hr = createUser(Role.HR);
        Cookie auth = login(hr);

        mvc.perform(get("/api/auth/me").cookie(auth).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("HR"));

        mvc.perform(post("/api/auth/logout").cookie(auth).with(randomIp()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/auth/me").cookie(auth).with(randomIp()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPassword_is401() throws Exception {
        User hr = createUser(Role.HR);
        attemptLogin(hr.getUsername(), "not-the-password").andExpect(status().isUnauthorized());
    }

    @Test
    void expiredToken_withALiveSession_isRefreshed() throws Exception {
        User hr = createUser(Role.HR);
        Cookie auth = login(hr);
        JwtUtil.TokenClaims claims = jwtUtil.parsedToken(auth.getValue()).claims();

        // same claims, but expired a minute ago
        long now = System.currentTimeMillis();
        String expired = Jwts.builder()
                .subject(claims.userId().toString())
                .claim("sid", claims.sessionId().toString())
                .claim("username", claims.username())
                .claim("role", claims.role().name())
                .issuedAt(new Date(now - 120_000))
                .expiration(new Date(now - 60_000))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();

        Cookie renewed = mvc.perform(get("/api/auth/me")
                        .cookie(new Cookie(AuthCookieFactory.COOKIE_NAME, expired))
                        .with(randomIp()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie(AuthCookieFactory.COOKIE_NAME);

        assertThat(renewed).isNotNull();
        assertThat(renewed.getValue()).isNotEmpty().isNotEqualTo(expired);
        assertThat(jwtUtil.parsedToken(renewed.getValue()).status()).isEqualTo(JwtUtil.TokenStatus.VALID);
    }

    @Test
    void suspendingAnAccount_endsItsSessionImmediately() throws Exception {
        User hr = createUser(Role.HR);
        Cookie auth = login(hr);

        hr.setStatus(AccountStatus.SUSPENDED);
        userRepository.save(hr);

        mvc.perform(get("/api/auth/me").cookie(auth).with(randomIp()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void forgedToken_isRejected() throws Exception {
        mvc.perform(get("/api/auth/me")
                        .cookie(new Cookie(AuthCookieFactory.COOKIE_NAME, "not.a.jwt"))
                        .with(randomIp()))
                .andExpect(status().isUnauthorized());
    }
}
