package com.example.psa.integration;

import com.example.psa.entity.Position;
import com.example.psa.enums.Role;
import com.example.psa.repository.PositionRepository;
import com.example.psa.security.RlsContext;
import com.example.psa.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LengthOfServiceIntegrationTest extends IntegrationTest {
    @Autowired PositionRepository positionRepository;

    private void addEmployee(Cookie as, String lastName, LocalDate hire, LocalDate end) throws Exception {
        UUID positionId = RlsContext.asSystem(() -> {
            Position p = new Position();
            p.setName("Pos-" + UUID.randomUUID().toString().substring(0, 8));
            return positionRepository.save(p).getId();
        });
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String body = """
                {"firstName":"Lena","lastName":"%s","email":"%s@example.test","employeeNumber":"LOS-%s",
                 "hireDate":"%s","contractEndDate":"%s","positionId":"%s"}
                """.formatted(lastName, tag, tag, hire, end, positionId);
        mvc.perform(post("/api/employees").cookie(as).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void ranksMostServiceFirst_searches_andFiltersToThoseDueForReview() throws Exception {
        Cookie hr = login(createUser(Role.HR));
        String tag = "Svc" + UUID.randomUUID().toString().substring(0, 6);
        LocalDate today = LocalDate.now();
        addEmployee(hr, tag + "Short", today.minusMonths(3), today.plusMonths(3));
        addEmployee(hr, tag + "Long", today.minusYears(6), today.plusMonths(1));

        mvc.perform(get("/api/employees/length-of-service").param("q", tag).cookie(hr).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].lastName").value(tag + "Long"))
                .andExpect(jsonPath("$.content[0].serviceLength.reviewDue").value(true))
                .andExpect(jsonPath("$.content[1].lastName").value(tag + "Short"))
                .andExpect(jsonPath("$.content[1].serviceLength.reviewDue").value(false));

        mvc.perform(get("/api/employees/length-of-service").param("q", tag).param("review", "true")
                        .cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].lastName").value(tag + "Long"));

        mvc.perform(get("/api/employees/length-of-service").param("q", tag).param("size", "1").param("page", "1")
                        .cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].lastName").value(tag + "Short"));
    }

    @Test
    void nonStaffCantSeeIt() throws Exception {
        Cookie user = login(createUser(Role.USER));
        mvc.perform(get("/api/employees/length-of-service").cookie(user).with(randomIp()))
                .andExpect(status().isForbidden());
    }
}
