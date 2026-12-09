package com.example.psa.integration;

import com.example.psa.entity.User;
import com.example.psa.enums.Role;
import com.example.psa.security.RlsContext;
import com.example.psa.service.MailService;
import com.example.psa.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EmailVerificationIntegrationTest extends IntegrationTest {
    private static final Pattern LINK = Pattern.compile("/verify-email/([A-Za-z0-9_-]+)");
    private static final String SUBJECT = "Confirm your email for PSA";

    @MockitoBean MailService mailService;
    @Autowired PlatformTransactionManager txManager;

    @BeforeEach
    void mailIsSetUp() {
        when(mailService.isEnabled()).thenReturn(true);
        when(mailService.send(anyString(), anyString(), anyString())).thenReturn(true);
    }

    private String emailedToken(String to) {
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(mailService, timeout(5000)).send(eq(to), eq(SUBJECT), body.capture());
        Matcher m = LINK.matcher(body.getValue());
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    private ResultActions confirm(String token) throws Exception {
        return mvc.perform(post("/api/auth/email/verify/" + token).with(randomIp()));
    }

    private boolean verified(String username) {
        return RlsContext.asSystem(() -> new TransactionTemplate(txManager).execute(
                tx -> userRepository.findByUsername(username).orElseThrow().isEmailVerified()));
    }

    @Test
    void signUp_sendsALink_andConfirmingMarksTheAccount() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String email = "signup-" + tag + "@example.test";
        String username = "su" + tag;
        mvc.perform(post("/api/auth/register").with(randomIp()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"firstName":"Sam","lastName":"Signup","email":"%s","username":"%s","password":"%s"}
                        """.formatted(email, username, PASSWORD)))
                .andExpect(status().is2xxSuccessful());

        String token = emailedToken(email);
        assertThat(verified(username)).isFalse();

        confirm(token).andExpect(status().isOk()).andExpect(jsonPath("$.username").value(username));
        assertThat(verified(username)).isTrue();
        confirm(token).andExpect(status().isNotFound());   // one use only

        Cookie admin = login(createUser(Role.ADMIN));
        mvc.perform(get("/api/admin/accounts").cookie(admin).with(randomIp()))
                .andExpect(jsonPath("$[?(@.username == '" + username + "')].emailVerified").value(true));
    }

    @Test
    void signedIn_canAskForALink_andSeeTheirStatus() throws Exception {
        User hr = createUnverifiedUser(Role.HR);
        Cookie c = login(hr);
        String email = hr.getPeople().getEmail();

        mvc.perform(get("/api/auth/email/status").cookie(c).with(randomIp()))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.verified").value(false));

        mvc.perform(post("/api/auth/email/send").cookie(c).with(csrf()).with(randomIp()))
                .andExpect(status().isAccepted());
        confirm(emailedToken(email)).andExpect(status().isOk());

        mvc.perform(get("/api/auth/email/status").cookie(c).with(randomIp()))
                .andExpect(jsonPath("$.verified").value(true));
        mvc.perform(post("/api/auth/email/send").cookie(c).with(csrf()).with(randomIp()))
                .andExpect(status().isBadRequest());   // already confirmed
    }

    @Test
    void changingTheEmail_makesItUnverifiedAgain_andOldLinksStopWorking() throws Exception {
        User user = createUnverifiedUser(Role.HR);
        String oldEmail = user.getPeople().getEmail();
        mvc.perform(post("/api/auth/email/resend").with(randomIp()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + oldEmail + "\"}")).andExpect(status().isAccepted());
        String token = emailedToken(oldEmail);

        RlsContext.asSystem(() -> {
            var p = peopleRepository.findById(user.getPeople().getId()).orElseThrow();
            p.setEmail("changed-" + oldEmail);
            peopleRepository.save(p);
        });
        confirm(token).andExpect(status().isNotFound());
        assertThat(verified(user.getUsername())).isFalse();
    }

    private ResultActions changeEmail(Cookie c, String email, String password) throws Exception {
        return mvc.perform(put("/api/auth/email").cookie(c).with(csrf()).with(randomIp())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"currentPassword\":\"" + password + "\"}"));
    }

    @Test
    void anAdminWithNoEmail_addsTheirOwn_andConfirmsIt() throws Exception {
        User admin = createUser(Role.ADMIN);
        RlsContext.asSystem(() -> {
            var p = peopleRepository.findById(admin.getPeople().getId()).orElseThrow();
            p.setEmail(null);
            peopleRepository.save(p);
        });
        Cookie c = login(admin);
        String email = "own-" + UUID.randomUUID().toString().substring(0, 8) + "@example.test";

        changeEmail(c, email, "wrong-password").andExpect(status().isBadRequest());
        changeEmail(c, email, PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.verified").value(false));

        confirm(emailedToken(email)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/email/status").cookie(c).with(randomIp()))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.verified").value(true));
    }

    @Test
    void hr_changingToAnEmailInUse_isRefused_andAChangeUnconfirms() throws Exception {
        User hr = createUser(Role.HR);           // starts confirmed
        User other = createUser(Role.HR);
        Cookie c = login(hr);

        changeEmail(c, other.getPeople().getEmail(), PASSWORD).andExpect(status().isConflict());

        String fresh = "new-" + UUID.randomUUID().toString().substring(0, 8) + "@example.test";
        changeEmail(c, fresh, PASSWORD).andExpect(status().isOk());
        assertThat(verified(hr.getUsername())).isFalse();
        emailedToken(fresh);
    }

    @Test
    void publicResend_givesTheSameAnswerForUnknownEmails() throws Exception {
        mvc.perform(post("/api/auth/email/resend").with(randomIp()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"no-one@example.test\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.mailConfigured").value(true));
        verify(mailService, after(300).never()).send(any(), any(), any());
    }
}
