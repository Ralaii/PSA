package com.example.psa.support;

import com.example.psa.entity.People;
import com.example.psa.entity.User;
import com.example.psa.enums.AccountStatus;
import com.example.psa.enums.Role;
import com.example.psa.repository.PeopleRepository;
import com.example.psa.repository.UserRepository;
import com.example.psa.security.AuthCookieFactory;
import com.example.psa.security.RlsContext;
import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Full app against a real Postgres (Testcontainers, migrated by Flyway). Needs Docker.
 * The container is started once and shared by every subclass, so the Spring context is cached too.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTest {

    protected static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16")
            .withInitScript("rls-test-init.sql");

    static {
        POSTGRES.start();
    }

    /**
     * Like production with Row Level Security on: Flyway migrates as the owner ("test"), the app
     * connects as psa_app, so every integration test also checks the policies don't get in the way.
     */
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", () -> "psa_app");
        r.add("spring.datasource.password", () -> "psa_app");
        r.add("spring.flyway.url", POSTGRES::getJdbcUrl);
        r.add("spring.flyway.user", POSTGRES::getUsername);
        r.add("spring.flyway.password", POSTGRES::getPassword);
    }

    protected static final String PASSWORD = "Correct-Horse-9";

    @Autowired protected MockMvc mvc;
    @Autowired protected UserRepository userRepository;
    @Autowired protected PeopleRepository peopleRepository;
    @Autowired protected PasswordEncoder passwordEncoder;

    /** An ACTIVE account with {@link #PASSWORD} and a confirmed email. */
    protected User createUser(Role role) {
        return RlsContext.asSystem(() -> createUserAsSystem(role, true));
    }

    /** Same, but the email isn't confirmed. */
    protected User createUnverifiedUser(Role role) {
        return RlsContext.asSystem(() -> createUserAsSystem(role, false));
    }

    private User createUserAsSystem(Role role, boolean verified) {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        People p = new People();
        p.setFirstName("Test");
        p.setLastName(role.name() + "-" + tag);
        p.setEmail(tag + "@example.test");
        p = peopleRepository.save(p);

        User u = new User();
        u.setPeople(p);
        u.setUsername(role.name().toLowerCase() + "-" + tag);
        u.setPassword(passwordEncoder.encode(PASSWORD));
        u.setRole(role);
        u.setStatus(AccountStatus.ACTIVE);
        if (verified) u.markEmailVerified(p.getEmail(), java.time.Instant.now());
        return userRepository.save(u);
    }

    /** The one Super Admin (a unique index allows only one), created on first use. */
    protected User superAdmin() {
        return userRepository.findFirstByRole(Role.SUPERADMIN).orElseGet(() -> createUser(Role.SUPERADMIN));
    }

    /** Each request looks like it comes from a different client, so the per-IP rate limit stays out of the way. */
    protected static RequestPostProcessor randomIp() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        String ip = "10." + r.nextInt(256) + "." + r.nextInt(256) + "." + r.nextInt(1, 255);
        return req -> {
            req.addHeader("X-Client-IP", ip);
            return req;
        };
    }

    protected ResultActions attemptLogin(String username, String password) throws Exception {
        return mvc.perform(post("/api/auth/login")
                .with(randomIp())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
    }

    /** Logs in and returns the auth cookie. */
    protected Cookie login(User user) throws Exception {
        Cookie c = attemptLogin(user.getUsername(), PASSWORD)
                .andReturn().getResponse().getCookie(AuthCookieFactory.COOKIE_NAME);
        if (c == null || c.getValue().isEmpty()) {
            throw new AssertionError("login as " + user.getUsername() + " gave no auth cookie");
        }
        return c;
    }
}
