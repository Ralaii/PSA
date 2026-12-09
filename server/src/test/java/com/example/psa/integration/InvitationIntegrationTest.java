package com.example.psa.integration;

import com.example.psa.enums.Role;
import com.example.psa.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class InvitationIntegrationTest extends IntegrationTest {

    private static String newEmail() {
        return "inv-" + UUID.randomUUID().toString().substring(0, 8) + "@example.test";
    }

    private ResultActions invite(Cookie as, String email, String role) throws Exception {
        return mvc.perform(post("/api/admin/invitations").cookie(as).with(csrf()).with(randomIp())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"role\":\"" + role + "\"}"));
    }

    private static String tokenOf(ResultActions created) throws Exception {
        String link = JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.link");
        return link.substring(link.lastIndexOf('/') + 1);
    }

    private ResultActions accept(String token, String username) throws Exception {
        return mvc.perform(post("/api/auth/invitations/" + token + "/accept").with(randomIp())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD
                        + "\",\"firstName\":\"Ana\",\"lastName\":\"Reyes\"}"));
    }

    @Test
    void invite_preview_accept_thenSignInAsHr() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        String email = newEmail();

        ResultActions created = invite(admin, email, "HR")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.emailed").value(false))   // no SMTP in tests
                .andExpect(jsonPath("$.mailConfigured").value(false));
        String token = tokenOf(created);

        mvc.perform(get("/api/auth/invitations/" + token).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("HR"));

        String username = "ana" + UUID.randomUUID().toString().substring(0, 6);
        accept(token, username).andExpect(status().isOk());

        attemptLogin(username, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("HR"));

        // a link works once
        accept(token, username + "x").andExpect(status().isNotFound());
        mvc.perform(get("/api/auth/invitations/" + token).with(randomIp())).andExpect(status().isNotFound());
    }

    @Test
    void revokedInvite_stopsWorking_andDisappearsFromTheList() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        ResultActions created = invite(admin, newEmail(), "HR").andExpect(status().isCreated());
        String id = JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.id");
        String token = tokenOf(created);

        mvc.perform(delete("/api/admin/invitations/" + id).cookie(admin).with(csrf()).with(randomIp()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/invitations/" + token).with(randomIp())).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/invitations").cookie(admin).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + id + "')]").isEmpty());
    }

    @Test
    void secondOpenInvite_forTheSameEmail_isRefused() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        String email = newEmail();
        invite(admin, email, "HR").andExpect(status().isCreated());
        invite(admin, email.toUpperCase(), "HR").andExpect(status().isConflict());
    }

    @Test
    void onlyAdminsCanInvite_andOnlyAsHrOrAdmin() throws Exception {
        invite(login(createUser(Role.HR)), newEmail(), "HR").andExpect(status().isForbidden());
        invite(login(createUser(Role.ADMIN)), newEmail(), "USER").andExpect(status().isBadRequest());
    }

    @Test
    void unknownToken_is404() throws Exception {
        mvc.perform(get("/api/auth/invitations/not-a-real-token").with(randomIp()))
                .andExpect(status().isNotFound());
    }
}
