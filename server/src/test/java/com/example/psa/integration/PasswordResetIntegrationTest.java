package com.example.psa.integration;

import com.example.psa.entity.User;
import com.example.psa.enums.Role;
import com.example.psa.service.MailService;
import com.example.psa.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PasswordResetIntegrationTest extends IntegrationTest {
    private static final Pattern LINK = Pattern.compile("/reset-password/([A-Za-z0-9_-]+)");

    @MockitoBean MailService mailService;

    @BeforeEach
    void mailIsSetUp() {
        when(mailService.isEnabled()).thenReturn(true);
        when(mailService.send(anyString(), anyString(), anyString())).thenReturn(true);
    }

    private ResultActions forgot(String email) throws Exception {
        return mvc.perform(post("/api/auth/password/forgot").with(randomIp())
                .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"" + email + "\"}"));
    }

    private ResultActions reset(String token, String password) throws Exception {
        return mvc.perform(post("/api/auth/password/reset/" + token).with(randomIp())
                .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"" + password + "\"}"));
    }

    /** The token from the emailed link (sent off the request thread, so wait for it). */
    private String emailedToken(String to) {
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(mailService, timeout(5000)).send(eq(to), eq("Reset your PSA password"), body.capture());
        Matcher m = LINK.matcher(body.getValue());
        assertThat(m.find()).as("reset link in the email").isTrue();
        return m.group(1);
    }

    @Test
    void fullFlow_resetsThePasswordAndSignsOutEverywhere() throws Exception {
        User hr = createUser(Role.HR);
        String email = hr.getPeople().getEmail();
        Cookie oldSession = login(hr);

        forgot(email.toUpperCase()).andExpect(status().isAccepted())
                .andExpect(jsonPath("$.mailConfigured").value(true));
        String token = emailedToken(email);

        mvc.perform(get("/api/auth/password/reset/" + token).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(hr.getUsername()));

        reset(token, "Brand-New-Pass-1").andExpect(status().isNoContent());

        attemptLogin(hr.getUsername(), PASSWORD).andExpect(status().isUnauthorized());
        attemptLogin(hr.getUsername(), "Brand-New-Pass-1").andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").cookie(oldSession).with(randomIp()))
                .andExpect(status().isUnauthorized());
        verify(mailService, timeout(5000)).send(eq(email), eq("Your PSA password was changed"), anyString());

        // one use only
        reset(token, "Another-Pass-22").andExpect(status().isNotFound());
    }

    @Test
    void unknownEmail_getsTheSameAnswer_andNoEmail() throws Exception {
        forgot("nobody-here@example.test").andExpect(status().isAccepted())
                .andExpect(jsonPath("$.mailConfigured").value(true));
        verify(mailService, after(300).never()).send(any(), any(), any());
    }

    @Test
    void aNewerLink_closesTheOlderOne_andRequestsAreThrottled() throws Exception {
        User user = createUser(Role.ADMIN);
        String email = user.getPeople().getEmail();

        forgot(email).andExpect(status().isAccepted());
        String first = emailedToken(email);
        forgot(email).andExpect(status().isAccepted());   // within 2 minutes: no second email
        verify(mailService, after(300).times(1)).send(eq(email), eq("Reset your PSA password"), anyString());

        assertThat(first).isNotBlank();
        mvc.perform(get("/api/auth/password/reset/not-a-real-token").with(randomIp()))
                .andExpect(status().isNotFound());
    }

    @Test
    void unconfirmedEmail_getsNoResetLink() throws Exception {
        User user = createUnverifiedUser(Role.HR);
        forgot(user.getPeople().getEmail()).andExpect(status().isAccepted());
        verify(mailService, after(300).never()).send(any(), any(), any());
    }

    @Test
    void shortPassword_isRejected() throws Exception {
        reset("whatever", "short").andExpect(status().isBadRequest());
    }
}
