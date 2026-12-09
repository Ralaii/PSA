package com.example.psa.integration;

import com.example.psa.entity.User;
import com.example.psa.enums.Role;
import com.example.psa.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LoginLockoutIntegrationTest extends IntegrationTest {

    @Test
    void fiveWrongPasswords_lockTheAccount_evenFromOtherIps() throws Exception {
        User hr = createUser(Role.HR);

        for (int i = 0; i < 5; i++) {
            attemptLogin(hr.getUsername(), "wrong-" + i).andExpect(status().isUnauthorized());
        }

        // attemptLogin uses a new IP every time, so this is the per-account lock, not the per-IP limit
        attemptLogin(hr.getUsername(), PASSWORD)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Too many failed sign-in attempts")));
    }

    @Test
    void aSuccessfulLogin_resetsTheCount() throws Exception {
        User hr = createUser(Role.HR);

        for (int i = 0; i < 4; i++) {
            attemptLogin(hr.getUsername(), "wrong").andExpect(status().isUnauthorized());
        }
        attemptLogin(hr.getUsername(), PASSWORD).andExpect(status().isOk());
        for (int i = 0; i < 4; i++) {
            attemptLogin(hr.getUsername(), "wrong").andExpect(status().isUnauthorized());
        }
        attemptLogin(hr.getUsername(), PASSWORD).andExpect(status().isOk());
    }
}
