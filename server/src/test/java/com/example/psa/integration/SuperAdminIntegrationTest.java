package com.example.psa.integration;

import com.example.psa.entity.User;
import com.example.psa.enums.Role;
import com.example.psa.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SuperAdminIntegrationTest extends IntegrationTest {

    private ResultActions setStatus(Cookie as, UUID id, String s) throws Exception {
        return mvc.perform(patch("/api/admin/accounts/" + id + "/status").cookie(as).with(csrf()).with(randomIp())
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + s + "\"}"));
    }

    private ResultActions setRole(Cookie as, UUID id, String r) throws Exception {
        return mvc.perform(patch("/api/admin/accounts/" + id + "/role").cookie(as).with(csrf()).with(randomIp())
                .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"" + r + "\"}"));
    }

    private ResultActions invite(Cookie as, String role) throws Exception {
        String email = "sa-" + UUID.randomUUID().toString().substring(0, 8) + "@example.test";
        return mvc.perform(post("/api/admin/invitations").cookie(as).with(csrf()).with(randomIp())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"role\":\"" + role + "\"}"));
    }

    @Test
    void superAdmin_canDoEverythingAnAdminCan() throws Exception {
        Cookie sa = login(superAdmin());
        mvc.perform(get("/api/admin/backup").cookie(sa).with(randomIp())).andExpect(status().isOk());
        mvc.perform(get("/api/admin/accounts").cookie(sa).with(randomIp())).andExpect(status().isOk());
        mvc.perform(get("/api/employees").cookie(sa).with(randomIp())).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").cookie(sa).with(randomIp()))
                .andExpect(jsonPath("$.role").value("SUPERADMIN"));
    }

    @Test
    void anAdmin_cantTouchTheSuperAdmin() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        UUID sa = superAdmin().getId();

        setStatus(admin, sa, "SUSPENDED").andExpect(status().isForbidden());
        setRole(admin, sa, "HR").andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/accounts/" + sa).cookie(admin).with(csrf()).with(randomIp()))
                .andExpect(status().isForbidden());
    }

    @Test
    void anAdmin_managesHrOnly() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        User otherAdmin = createUser(Role.ADMIN);
        User hr = createUser(Role.HR);

        setStatus(admin, otherAdmin.getId(), "SUSPENDED").andExpect(status().isForbidden());
        setRole(admin, otherAdmin.getId(), "HR").andExpect(status().isForbidden());
        setRole(admin, hr.getId(), "ADMIN").andExpect(status().isForbidden());
        invite(admin, "ADMIN").andExpect(status().isForbidden());

        setStatus(admin, hr.getId(), "SUSPENDED").andExpect(status().isOk());
        invite(admin, "HR").andExpect(status().isCreated());
    }

    @Test
    void theSuperAdmin_managesAdmins() throws Exception {
        Cookie sa = login(superAdmin());
        User admin = createUser(Role.ADMIN);
        User hr = createUser(Role.HR);

        setStatus(sa, admin.getId(), "SUSPENDED").andExpect(status().isOk());
        setStatus(sa, admin.getId(), "ACTIVE").andExpect(status().isOk());
        setRole(sa, admin.getId(), "HR").andExpect(status().isOk()).andExpect(jsonPath("$.role").value("HR"));
        setRole(sa, hr.getId(), "ADMIN").andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"));
        invite(sa, "ADMIN").andExpect(status().isCreated());
        // nobody can make a second Super Admin through the role endpoint
        setRole(sa, hr.getId(), "SUPERADMIN").andExpect(status().isBadRequest());
    }

    @Test
    void theSuperAdminRole_canBeHandedToAnActiveAdmin_andThereIsStillOnlyOne() throws Exception {
        User oldSa = superAdmin();
        User admin = createUser(Role.ADMIN);
        Cookie sa = login(oldSa);

        // a regular admin can't hand it on
        mvc.perform(post("/api/admin/accounts/" + oldSa.getId() + "/transfer-superadmin")
                        .cookie(login(createUser(Role.ADMIN))).with(csrf()).with(randomIp()))
                .andExpect(status().isForbidden());
        // only to an Admin
        mvc.perform(post("/api/admin/accounts/" + createUser(Role.HR).getId() + "/transfer-superadmin")
                        .cookie(sa).with(csrf()).with(randomIp()))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/admin/accounts/" + admin.getId() + "/transfer-superadmin")
                        .cookie(sa).with(csrf()).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("SUPERADMIN"));

        assertThat(userRepository.findById(oldSa.getId()).orElseThrow().getRole()).isEqualTo(Role.ADMIN);
        assertThat(userRepository.findById(admin.getId()).orElseThrow().getRole()).isEqualTo(Role.SUPERADMIN);
        assertThat(userRepository.countByRoleInAndStatus(java.util.Set.of(Role.SUPERADMIN),
                com.example.psa.enums.AccountStatus.ACTIVE)).isEqualTo(1);
        // the old Super Admin is now a regular Admin and can no longer manage Admins
        setStatus(sa, createUser(Role.ADMIN).getId(), "SUSPENDED").andExpect(status().isForbidden());
    }
}
