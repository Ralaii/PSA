package com.example.psa.integration;

import com.example.psa.entity.Position;
import com.example.psa.entity.User;
import com.example.psa.enums.Role;
import com.example.psa.repository.PositionRepository;
import com.example.psa.security.RlsContext;
import com.example.psa.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EmployeeAccountLinkIntegrationTest extends IntegrationTest {
    @Autowired PositionRepository positionRepository;

    private UUID position() {
        return RlsContext.asSystem(() -> {
            Position p = new Position();
            p.setName("Pos-" + UUID.randomUUID().toString().substring(0, 8));
            return positionRepository.save(p).getId();
        });
    }

    private ResultActions addEmployee(Cookie as, String email, String first) throws Exception {
        String number = "EMP-" + UUID.randomUUID().toString().substring(0, 8);
        String body = """
                {"firstName":"%s","lastName":"Linked","email":"%s","employeeNumber":"%s",
                 "hireDate":"2024-01-15","positionId":"%s"}
                """.formatted(first, email, number, position());
        return mvc.perform(post("/api/employees").cookie(as).with(csrf()).with(randomIp())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void addingAnEmployeeWithAStaffAccountsEmail_linksThem_andShowsInMyProfile() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        User hr = createUser(Role.HR);
        Cookie hrCookie = login(hr);

        addEmployee(admin, hr.getPeople().getEmail(), "Hazel").andExpect(status().isCreated());

        mvc.perform(get("/api/employees/me").cookie(hrCookie).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(org.hamcrest.Matchers.startsWith("Hazel")));

        // that person is an employee now: the same email again is a duplicate
        addEmployee(admin, hr.getPeople().getEmail(), "Again").andExpect(status().isConflict());
    }
}
