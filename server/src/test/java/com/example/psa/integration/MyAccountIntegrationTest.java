package com.example.psa.integration;

import com.example.psa.entity.User;
import com.example.psa.enums.Role;
import com.example.psa.security.AuthCookieFactory;
import com.example.psa.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MyAccountIntegrationTest extends IntegrationTest {

    private ResultActions changePassword(Cookie c, String current, String next) throws Exception {
        return mvc.perform(put("/api/auth/password").cookie(c).with(csrf()).with(randomIp())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"" + current + "\",\"newPassword\":\"" + next + "\"}"));
    }

    private ResultActions changeUsername(Cookie c, String username, String current) throws Exception {
        return mvc.perform(put("/api/auth/username").cookie(c).with(csrf()).with(randomIp())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"currentPassword\":\"" + current + "\"}"));
    }

    private ResultActions me(Cookie c) throws Exception {
        return mvc.perform(get("/api/auth/me").cookie(c).with(randomIp()));
    }

    @Test
    void signIn_withAConfirmedEmail_works_butNotWithAnUnconfirmedOne() throws Exception {
        User confirmed = createUser(Role.HR);
        attemptLogin(confirmed.getPeople().getEmail().toUpperCase(), PASSWORD).andExpect(status().isOk());

        User unconfirmed = createUnverifiedUser(Role.HR);
        attemptLogin(unconfirmed.getPeople().getEmail(), PASSWORD).andExpect(status().isUnauthorized());
        attemptLogin(unconfirmed.getUsername(), PASSWORD).andExpect(status().isOk());
    }

    @Test
    void changePassword_keepsThisDevice_andSignsOutTheOthers() throws Exception {
        User hr = createUser(Role.HR);
        Cookie here = login(hr);
        Cookie otherDevice = login(hr);

        changePassword(here, "wrong-password", "Brand-New-Pass-1").andExpect(status().isBadRequest());
        changePassword(here, PASSWORD, PASSWORD).andExpect(status().isBadRequest());   // must differ
        changePassword(here, PASSWORD, "short").andExpect(status().isBadRequest());

        changePassword(here, PASSWORD, "Brand-New-Pass-1").andExpect(status().isNoContent());

        me(here).andExpect(status().isOk());
        me(otherDevice).andExpect(status().isUnauthorized());
        attemptLogin(hr.getUsername(), PASSWORD).andExpect(status().isUnauthorized());
        attemptLogin(hr.getUsername(), "Brand-New-Pass-1").andExpect(status().isOk());
    }

    @Test
    void changeUsername_issuesAFreshToken_andTheOldNameStopsWorking() throws Exception {
        User admin = createUser(Role.ADMIN);
        User other = createUser(Role.HR);
        Cookie c = login(admin);
        String fresh = "nu" + UUID.randomUUID().toString().substring(0, 8);

        changeUsername(c, other.getUsername().toUpperCase(), PASSWORD).andExpect(status().isConflict());
        changeUsername(c, "has@sign", PASSWORD).andExpect(status().isBadRequest());
        changeUsername(c, fresh, "wrong-password").andExpect(status().isBadRequest());

        MvcResult ok = changeUsername(c, fresh, PASSWORD).andExpect(status().isOk()).andReturn();
        Cookie renewed = ok.getResponse().getCookie(AuthCookieFactory.COOKIE_NAME);
        assertThat(renewed).isNotNull();
        me(renewed).andExpect(status().isOk());

        attemptLogin(admin.getUsername(), PASSWORD).andExpect(status().isUnauthorized());
        attemptLogin(fresh, PASSWORD).andExpect(status().isOk());
    }
}
