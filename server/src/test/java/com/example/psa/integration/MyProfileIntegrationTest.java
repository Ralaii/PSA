package com.example.psa.integration;

import com.example.psa.enums.Role;
import com.example.psa.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MyProfileIntegrationTest extends IntegrationTest {

    @Test
    void staffWithoutAnEmployeeRecord_get404WithAClearMessage() throws Exception {
        Cookie hr = login(createUser(Role.HR));
        // "/me" must not be read as an employee id (that would be a 400)
        mvc.perform(get("/api/employees/me").cookie(hr).with(randomIp()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Your account isn't linked to an employee record."));
    }

    @Test
    void nonStaff_cantOpenIt() throws Exception {
        Cookie user = login(createUser(Role.USER));
        mvc.perform(get("/api/employees/me").cookie(user).with(randomIp()))
                .andExpect(status().isForbidden());
    }
}
