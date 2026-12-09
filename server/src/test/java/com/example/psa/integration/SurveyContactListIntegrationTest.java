package com.example.psa.integration;

import com.example.psa.entity.Position;
import com.example.psa.entity.Project;
import com.example.psa.enums.Role;
import com.example.psa.repository.PositionRepository;
import com.example.psa.repository.ProjectRepository;
import com.example.psa.security.RlsContext;
import com.example.psa.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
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

class SurveyContactListIntegrationTest extends IntegrationTest {
    @Autowired PositionRepository positionRepository;
    @Autowired ProjectRepository projectRepository;
    @Autowired com.example.psa.repository.AuditLogRepository auditLogRepository;

    private String addEmployee(Cookie as, String lastName, String phone) throws Exception {
        UUID positionId = RlsContext.asSystem(() -> {
            Position p = new Position();
            p.setName("Pos-" + UUID.randomUUID().toString().substring(0, 8));
            return positionRepository.save(p).getId();
        });
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String body = """
                {"firstName":"Cy","lastName":"%s","email":"%s@example.test","employeeNumber":"CL-%s","phoneNum":"%s",
                 "hireDate":"2025-01-06","contractEndDate":"2025-12-31","positionId":"%s"}
                """.formatted(lastName, tag, tag, phone, positionId);
        String json = mvc.perform(post("/api/employees").cookie(as).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    private void addMember(Cookie as, UUID projectId, String employeeId, LocalDate start, LocalDate end) throws Exception {
        String body = """
                {"employeeId":"%s","projectPosition":"Enumerator","startDate":"%s","endDate":"%s"}
                """.formatted(employeeId, start, end);
        mvc.perform(post("/api/project/" + projectId + "/members").cookie(as).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    void listsCurrentMembersByName_withTheirContacts_andFormerOnRequest() throws Exception {
        Cookie hr = login(createUser(Role.HR));
        String tag = "Cl" + UUID.randomUUID().toString().substring(0, 6);
        UUID projectId = RlsContext.asSystem(() -> {
            Project p = new Project();
            p.setName("Survey " + tag);
            p.setDescription("test");
            return projectRepository.save(p).getId();
        });
        LocalDate today = LocalDate.now();
        addMember(hr, projectId, addEmployee(hr, tag + "Zamora", "09171234567"), today.minusMonths(1), today.plusMonths(2));
        addMember(hr, projectId, addEmployee(hr, tag + "Abad", "09180000000"), today.minusMonths(1), today.plusMonths(2));
        addMember(hr, projectId, addEmployee(hr, tag + "Old", "09190000000"), today.minusMonths(6), today.minusMonths(3));

        mvc.perform(get("/api/project/" + projectId + "/contact-list").cookie(hr).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Survey " + tag))
                .andExpect(jsonPath("$.rows", hasSize(2)))
                .andExpect(jsonPath("$.rows[0].lastName").value(tag + "Abad"))
                .andExpect(jsonPath("$.rows[1].lastName").value(tag + "Zamora"))
                .andExpect(jsonPath("$.rows[1].mobile").value("09171234567"))
                .andExpect(jsonPath("$.rows[1].surveyPosition").value("Enumerator"))
                .andExpect(jsonPath("$.rows[1].current").value(true));

        mvc.perform(get("/api/project/" + projectId + "/contact-list").param("includeFormer", "true").cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.rows", hasSize(3)))
                .andExpect(jsonPath("$.rows[1].lastName").value(tag + "Old"))
                .andExpect(jsonPath("$.rows[1].current").value(false));
    }

    @Test
    void exportingTheList_isRecordedInTheAuditLog() throws Exception {
        Cookie hr = login(createUser(Role.HR));
        String tag = "Cx" + UUID.randomUUID().toString().substring(0, 6);
        UUID projectId = RlsContext.asSystem(() -> {
            Project p = new Project();
            p.setName("Survey " + tag);
            p.setDescription("test");
            return projectRepository.save(p).getId();
        });
        LocalDate today = LocalDate.now();
        addMember(hr, projectId, addEmployee(hr, tag + "One", "09170000001"), today.minusDays(5), today.plusDays(30));

        mvc.perform(post("/api/project/" + projectId + "/contact-list/export").cookie(hr).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"format\":\"EXCEL\",\"includeFormer\":false}"))
                .andExpect(status().isNoContent());

        var audit = RlsContext.asSystem(() -> auditLogRepository.findFirstByEntityTypeOrderByCreatedAtDesc("SURVEY_CONTACT_LIST"));
        org.junit.jupiter.api.Assertions.assertTrue(audit.isPresent());
        org.junit.jupiter.api.Assertions.assertEquals(projectId, audit.get().getEntity_id());
        org.junit.jupiter.api.Assertions.assertEquals("DOWNLOAD", audit.get().getAction());
        org.junit.jupiter.api.Assertions.assertEquals("EXCEL", audit.get().getChanges().get("format"));
        org.junit.jupiter.api.Assertions.assertEquals("1", audit.get().getChanges().get("people"));

        mvc.perform(post("/api/project/" + projectId + "/contact-list/export").cookie(hr).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"format\":\"FAX\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownSurveyIs404_andNonStaffIs403() throws Exception {
        Cookie hr = login(createUser(Role.HR));
        mvc.perform(get("/api/project/" + UUID.randomUUID() + "/contact-list").cookie(hr).with(randomIp()))
                .andExpect(status().isNotFound());
        Cookie user = login(createUser(Role.USER));
        mvc.perform(get("/api/project/" + UUID.randomUUID() + "/contact-list").cookie(user).with(randomIp()))
                .andExpect(status().isForbidden());
    }
}
