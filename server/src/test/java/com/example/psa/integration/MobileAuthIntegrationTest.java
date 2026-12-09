package com.example.psa.integration;

import com.example.psa.entity.User;
import com.example.psa.enums.Role;
import com.example.psa.security.JwtFilter;
import com.example.psa.security.JwtUtil;
import com.example.psa.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The Kotlin app: token in the body, "Authorization: Bearer", no cookies, no CSRF token. */
class MobileAuthIntegrationTest extends IntegrationTest {

    @Autowired JwtUtil jwtUtil;
    @Value("${jwt.secret}") String jwtSecret;

    private String token(User u) throws Exception {
        String body = mvc.perform(post("/api/auth/token").with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + u.getUsername() + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value(u.getRole().name()))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private static String bearer(String t) {
        return "Bearer " + t;
    }

    @Test
    void tokenSignIn_thenBearerRequests_thenLogout() throws Exception {
        User hr = createUser(Role.HR);
        String t = token(hr);

        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(t)).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("HR"));
        mvc.perform(get("/api/employees").header(HttpHeaders.AUTHORIZATION, bearer(t)).with(randomIp()))
                .andExpect(status().isOk());

        mvc.perform(post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, bearer(t)).with(randomIp()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(t)).with(randomIp()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void bearerRequests_needNoCsrfToken() throws Exception {
        String t = token(createUser(Role.USER));

        mvc.perform(multipart("/api/document/user/documents")
                        .file(new MockMultipartFile("file", "cv.pdf", "application/pdf",
                                "%PDF-1.7 mobile".getBytes(StandardCharsets.ISO_8859_1)))
                        .param("type", "RESUME")
                        .header(HttpHeaders.AUTHORIZATION, bearer(t))
                        .with(randomIp()))
                .andExpect(status().isCreated());
    }

    @Test
    void expiredBearer_withALiveSession_comesBackRenewedInAHeader() throws Exception {
        User hr = createUser(Role.HR);
        JwtUtil.TokenClaims c = jwtUtil.parsedToken(token(hr)).claims();
        long now = System.currentTimeMillis();
        String expired = Jwts.builder()
                .subject(c.userId().toString())
                .claim("sid", c.sessionId().toString())
                .claim("username", c.username())
                .claim("role", c.role().name())
                .issuedAt(new Date(now - 120_000))
                .expiration(new Date(now - 60_000))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();

        MockHttpServletResponse res = mvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(expired)).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
                .andReturn().getResponse();

        String renewed = res.getHeader(JwtFilter.RENEWED_TOKEN_HEADER);
        assertThat(renewed).isNotBlank().isNotEqualTo(expired);
        assertThat(jwtUtil.parsedToken(renewed).status()).isEqualTo(JwtUtil.TokenStatus.VALID);
    }

    @Test
    void garbageBearer_is401() throws Exception {
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer nope").with(randomIp()))
                .andExpect(status().isUnauthorized());
    }
}
