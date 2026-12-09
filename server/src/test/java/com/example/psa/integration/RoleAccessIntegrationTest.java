package com.example.psa.integration;

import com.example.psa.enums.Role;
import com.example.psa.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RoleAccessIntegrationTest extends IntegrationTest {

    @Test
    void anonymous_is401() throws Exception {
        mvc.perform(get("/api/employees").with(randomIp())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/backup").with(randomIp())).andExpect(status().isUnauthorized());
    }

    @Test
    void user_cantReachHrOrAdminPages() throws Exception {
        Cookie user = login(createUser(Role.USER));
        mvc.perform(get("/api/employees").cookie(user).with(randomIp())).andExpect(status().isForbidden());
        mvc.perform(get("/api/dashboard").cookie(user).with(randomIp())).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/backup").cookie(user).with(randomIp())).andExpect(status().isForbidden());
        mvc.perform(get("/api/document/documents").cookie(user).with(randomIp())).andExpect(status().isForbidden());
    }

    @Test
    void hr_reachesHrPages_butNotAdmin() throws Exception {
        Cookie hr = login(createUser(Role.HR));
        mvc.perform(get("/api/employees").cookie(hr).with(randomIp())).andExpect(status().isOk());
        mvc.perform(get("/api/document/documents").cookie(hr).with(randomIp())).andExpect(status().isOk());
        mvc.perform(get("/api/admin/backup").cookie(hr).with(randomIp())).andExpect(status().isForbidden());
    }

    @Test
    void admin_reachesAdminPages() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        mvc.perform(get("/api/admin/backup").cookie(admin).with(randomIp())).andExpect(status().isOk());
        mvc.perform(get("/api/employees").cookie(admin).with(randomIp())).andExpect(status().isOk());
    }

    @Test
    void unknownApiPath_isDenied() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        mvc.perform(get("/api/does-not-exist").cookie(admin).with(randomIp())).andExpect(status().isForbidden());
    }
}
