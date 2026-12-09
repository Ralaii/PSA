package com.example.psa.integration;

import com.example.psa.enums.Role;
import com.example.psa.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DocumentOwnershipIntegrationTest extends IntegrationTest {

    private static final String OWN = "/api/document/user/documents";

    private static MockMultipartFile file(String name, String content) {
        return new MockMultipartFile("file", name, "application/pdf", content.getBytes(StandardCharsets.ISO_8859_1));
    }

    @Test
    void aUserCantDownloadSomeoneElsesDocument() throws Exception {
        Cookie alice = login(createUser(Role.USER));
        Cookie bob = login(createUser(Role.USER));

        String body = mvc.perform(multipart(OWN).file(file("resume.pdf", "%PDF-1.7 alice"))
                        .param("type", "RESUME")
                        .cookie(alice).with(csrf()).with(randomIp()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        mvc.perform(get(OWN + "/" + id).cookie(alice).with(randomIp())).andExpect(status().isOk());
        // 404, not 403: don't confirm the document exists
        mvc.perform(get(OWN + "/" + id).cookie(bob).with(randomIp())).andExpect(status().isNotFound());
    }

    @Test
    void nonPdf_isRejectedWithAPlainMessage() throws Exception {
        Cookie alice = login(createUser(Role.USER));

        mvc.perform(multipart(OWN).file(file("resume.pdf", "MZ not really a pdf"))
                        .param("type", "RESUME")
                        .cookie(alice).with(csrf()).with(randomIp()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Only PDF files are allowed."));
    }

    @Test
    void usersCantUploadContracts() throws Exception {
        Cookie alice = login(createUser(Role.USER));

        mvc.perform(multipart(OWN).file(file("c.pdf", "%PDF-1.7 x"))
                        .param("type", "CONTRACT")
                        .cookie(alice).with(csrf()).with(randomIp()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadWithoutCsrfToken_isRejected() throws Exception {
        Cookie alice = login(createUser(Role.USER));

        mvc.perform(multipart(OWN).file(file("resume.pdf", "%PDF-1.7 x"))
                        .param("type", "RESUME")
                        .cookie(alice).with(randomIp()))
                .andExpect(status().isForbidden());
    }
}
