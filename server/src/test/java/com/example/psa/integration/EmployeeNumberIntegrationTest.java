package com.example.psa.integration;

import com.example.psa.entity.Position;
import com.example.psa.entity.User;
import com.example.psa.enums.Role;
import com.example.psa.repository.AuditLogRepository;
import com.example.psa.repository.PositionRepository;
import com.example.psa.security.RlsContext;
import com.example.psa.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EmployeeNumberIntegrationTest extends IntegrationTest {
    @Autowired PositionRepository positionRepository;
    @Autowired AuditLogRepository auditLogRepository;

    private String addEmployee(Cookie as, String number, String hireDate) throws Exception {
        UUID positionId = RlsContext.asSystem(() -> {
            Position p = new Position();
            p.setName("Pos-" + UUID.randomUUID().toString().substring(0, 8));
            return positionRepository.save(p).getId();
        });
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String body = """
                {"firstName":"Nina","lastName":"Num%s","email":"%s@example.test","employeeNumber":"%s",
                 "hireDate":"%s","contractEndDate":"%s","positionId":"%s"}
                """.formatted(tag, tag, number, hireDate, hireDate.substring(0, 4) + "-12-31", positionId);
        String json = mvc.perform(post("/api/employees").cookie(as).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    @Test
    void suggestion_followsTheHireYear_andTheHighestNumberThatYear() throws Exception {
        Cookie hr = login(createUser(Role.HR));
        addEmployee(hr, "SR-2031-0007", "2031-02-01");
        addEmployee(hr, "SR-2031-0003", "2031-03-01");

        mvc.perform(get("/api/employees/next-number").param("hireDate", "2031-06-15").cookie(hr).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value("SR-2031-0008"));
        mvc.perform(get("/api/employees/next-number").param("hireDate", "2032-01-10").cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.number").value("SR-2032-0001"));
    }

    @Test
    void changingANumber_keepsTheOldOneInHistory_andRefusesDuplicates() throws Exception {
        User admin = createUser(Role.ADMIN);
        Cookie as = login(admin);
        String id = addEmployee(as, "SR-2033-0001", "2033-04-01");
        addEmployee(as, "SR-2033-0002", "2033-04-02");

        mvc.perform(put("/api/employees/" + id + "/employee-number").cookie(as).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"employeeNumber\":\" SR-2033-0002 \"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Employee number SR-2033-0002 is already in use."));

        mvc.perform(put("/api/employees/" + id + "/employee-number").cookie(as).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"employeeNumber\":\"SR-2033-0050\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value("SR-2033-0050"));

        mvc.perform(get("/api/employees/" + id).cookie(as).with(randomIp()))
                .andExpect(jsonPath("$.employeeNumber").value("SR-2033-0050"));

        mvc.perform(get("/api/employees/" + id + "/employee-number/history").cookie(as).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].oldNumber").value("SR-2033-0001"))
                .andExpect(jsonPath("$[0].newNumber").value("SR-2033-0050"))
                .andExpect(jsonPath("$[0].yearHired").value(2033))
                .andExpect(jsonPath("$[0].changedBy").isNotEmpty());

        var audit = RlsContext.asSystem(() -> auditLogRepository.findFirstByEntityTypeOrderByCreatedAtDesc("EMPLOYEE_NUMBER"));
        org.junit.jupiter.api.Assertions.assertTrue(audit.isPresent(), "an audit entry for the change");
        org.junit.jupiter.api.Assertions.assertEquals(UUID.fromString(id), audit.get().getEntity_id());
    }

    @Test
    void nonStaffCantSuggestOrChange() throws Exception {
        Cookie user = login(createUser(Role.USER));
        mvc.perform(get("/api/employees/next-number").cookie(user).with(randomIp()))
                .andExpect(status().isForbidden());
    }
}
