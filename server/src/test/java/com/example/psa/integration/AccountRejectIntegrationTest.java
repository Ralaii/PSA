package com.example.psa.integration;

import com.example.psa.dto.request.RegisterRequest;
import com.example.psa.entity.User;
import com.example.psa.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import com.example.psa.enums.AccountStatus;
import com.example.psa.enums.Role;
import com.example.psa.security.RlsContext;
import com.example.psa.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountRejectIntegrationTest extends IntegrationTest {

    @Autowired AuthService authService;

    /** A pending sign-up. The /register endpoint is turned off, so this goes through the service it called. */
    private User signUp() {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String username = "su" + tag;
        RlsContext.asSystem(() -> authService.register(
                new RegisterRequest(username, PASSWORD, "Sign", "Up", tag + "@su.test")));
        return userRepository.findByUsername(username).orElseThrow();
    }

    @Test
    void theRegisterEndpoint_isTurnedOff() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        mvc.perform(post("/api/auth/register").with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"su" + tag + "\",\"password\":\"" + PASSWORD
                                + "\",\"firstName\":\"Sign\",\"lastName\":\"Up\",\"email\":\"" + tag + "@su.test\"}"))
                .andExpect(result -> assertThat(result.getResponse().getStatus()).isIn(401, 403));
        assertThat(userRepository.findByUsername("su" + tag)).isEmpty();
    }

    @Test
    void rejectingAPendingSignUp_deletesTheAccountAndThePerson() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        User pending = signUp();
        assertThat(pending.getStatus()).isEqualTo(AccountStatus.PENDING);
        UUID peopleId = RlsContext.asSystem(() -> userRepository.findById(pending.getId()).orElseThrow().getPeople().getId());

        mvc.perform(delete("/api/admin/accounts/" + pending.getId()).cookie(admin).with(csrf()).with(randomIp()))
                .andExpect(status().isNoContent());

        assertThat(userRepository.findById(pending.getId())).isEmpty();
        assertThat(RlsContext.asSystem(() -> peopleRepository.existsById(peopleId))).isFalse();
    }

    @Test
    void activeAccounts_cantBeRejected() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        User hr = createUser(Role.HR);
        mvc.perform(delete("/api/admin/accounts/" + hr.getId()).cookie(admin).with(csrf()).with(randomIp()))
                .andExpect(status().isConflict());
    }

    @Test
    void hrCantReject() throws Exception {
        Cookie hr = login(createUser(Role.HR));
        User pending = signUp();
        mvc.perform(delete("/api/admin/accounts/" + pending.getId()).cookie(hr).with(csrf()).with(randomIp()))
                .andExpect(status().isForbidden());
    }

    private org.springframework.test.web.servlet.ResultActions setStatus(Cookie admin, UUID id, String status) throws Exception {
        return mvc.perform(patch("/api/admin/accounts/" + id + "/status").cookie(admin).with(csrf()).with(randomIp())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + status + "\"}"));
    }

    @Test
    void aSignUp_canBeDisabled_reEnabledToAwaitingApproval_butNotActivatedDirectly() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        User pending = signUp();

        setStatus(admin, pending.getId(), "SUSPENDED").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));
        // enabling a never-approved sign-up sends it back to approval, it doesn't let them in
        setStatus(admin, pending.getId(), "ACTIVE").andExpect(status().isBadRequest());
        setStatus(admin, pending.getId(), "PENDING").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void aDisabledSignUp_canStillBeDeleted() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        User pending = signUp();
        setStatus(admin, pending.getId(), "SUSPENDED").andExpect(status().isOk());

        mvc.perform(delete("/api/admin/accounts/" + pending.getId()).cookie(admin).with(csrf()).with(randomIp()))
                .andExpect(status().isNoContent());
        assertThat(userRepository.findById(pending.getId())).isEmpty();
    }

    @Test
    void staff_canBeDisabledAndEnabled_butNotSentBackToApproval() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        User hr = createUser(Role.HR);

        setStatus(admin, hr.getId(), "SUSPENDED").andExpect(status().isOk());
        setStatus(admin, hr.getId(), "PENDING").andExpect(status().isBadRequest());
        setStatus(admin, hr.getId(), "ACTIVE").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void aDisabledStaffAccount_cantBeDeletedLikeASignUp() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        User hr = createUser(Role.HR);
        setStatus(admin, hr.getId(), "SUSPENDED").andExpect(status().isOk());

        mvc.perform(delete("/api/admin/accounts/" + hr.getId()).cookie(admin).with(csrf()).with(randomIp()))
                .andExpect(status().isConflict());
    }
}
