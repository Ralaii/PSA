package com.example.psa.integration;

import com.example.psa.entity.Position;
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

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CoeRequestLogIntegrationTest extends IntegrationTest {
    @Autowired PositionRepository positionRepository;
    @Autowired AuditLogRepository auditLogRepository;

    private String addEmployee(Cookie as) throws Exception {
        UUID positionId = RlsContext.asSystem(() -> {
            Position p = new Position();
            p.setName("Pos-" + UUID.randomUUID().toString().substring(0, 8));
            return positionRepository.save(p).getId();
        });
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String number = "COE-T-" + tag;
        String body = """
                {"firstName":"Cora","lastName":"Req%s","email":"%s@example.test","employeeNumber":"%s",
                 "hireDate":"2025-01-06","contractEndDate":"2025-12-31","positionId":"%s"}
                """.formatted(tag, tag, number, positionId);
        mvc.perform(post("/api/employees").cookie(as).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        return number;
    }

    private String body(String channel, String requestedOn, String ref, String coe, String purpose) {
        return """
                {"channel":"%s","requestedOn":"%s","referenceNumber":"%s","coeNumber":"%s","purpose":%s}
                """.formatted(channel, requestedOn, ref, coe, purpose == null ? "null" : "\"" + purpose + "\"");
    }

    private long coesThisMonth(Cookie as) throws Exception {
        String json = mvc.perform(get("/api/dashboard").cookie(as).with(randomIp()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.stats.coesThisMonth")).longValue();
    }

    @Test
    void logging_listsNewestFirst_audits_andCountsOnTheDashboard() throws Exception {
        Cookie hr = login(createUser(Role.HR));
        String emp = addEmployee(hr);
        String tag = UUID.randomUUID().toString().substring(0, 8);
        LocalDate today = LocalDate.now();
        long before = coesThisMonth(hr);

        mvc.perform(post("/api/hr/coe-requests/" + emp).cookie(hr).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("WALK_IN", today.minusYears(1).toString(), "R-" + tag, "A-" + tag, null)))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/hr/coe-requests/" + emp).cookie(hr).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("EMAIL", today.toString(), "R2-" + tag, "B-" + tag, " Bank loan ")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.purpose").value("Bank loan"))
                .andExpect(jsonPath("$.loggedBy").isNotEmpty());

        mvc.perform(get("/api/hr/coe-requests/" + emp).cookie(hr).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].coeNumber").value("B-" + tag))
                .andExpect(jsonPath("$[0].channel").value("EMAIL"))
                .andExpect(jsonPath("$[1].coeNumber").value("A-" + tag));

        assertEquals(before + 1, coesThisMonth(hr), "only the one requested this month is counted");

        var audit = RlsContext.asSystem(() -> auditLogRepository.findFirstByEntityTypeOrderByCreatedAtDesc("COE_REQUEST"));
        assertTrue(audit.isPresent(), "an audit entry for the log");
    }

    @Test
    void duplicateCoeNumber_isRefused_andMissingOrFutureFields_are400() throws Exception {
        Cookie admin = login(createUser(Role.ADMIN));
        String emp = addEmployee(admin);
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String today = LocalDate.now().toString();

        mvc.perform(post("/api/hr/coe-requests/" + emp).cookie(admin).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content(body("EMAIL", today, "R-" + tag, "D-" + tag, null)))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/hr/coe-requests/" + emp).cookie(admin).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content(body("EMAIL", today, "R9-" + tag, "d-" + tag, null)))
                .andExpect(status().isConflict());
        // the reference no. is unique too (case ignored)
        mvc.perform(post("/api/hr/coe-requests/" + emp).cookie(admin).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content(body("EMAIL", today, "r-" + tag, "E-" + tag, null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Reference no.")));

        mvc.perform(post("/api/hr/coe-requests/" + emp).cookie(admin).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("EMAIL", LocalDate.now().plusDays(2).toString(), "R-x" + tag, "F-" + tag, null)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/hr/coe-requests/" + emp).cookie(admin).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content(body("EMAIL", today, "", "G-" + tag, null)))
                .andExpect(status().isBadRequest());
    }

    private String log(Cookie as, String emp, String coe) throws Exception {
        String json = mvc.perform(post("/api/hr/coe-requests/" + emp).cookie(as).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("WALK_IN", LocalDate.now().toString(), "R-" + coe, coe, null)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    @Test
    void loggingSavesTheCoePdf_whichCanBeOpenedLater() throws Exception {
        Cookie hr = login(createUser(Role.HR));
        String emp = addEmployee(hr);
        String coe = "PDF-" + UUID.randomUUID().toString().substring(0, 8);
        String json = mvc.perform(post("/api/hr/coe-requests/" + emp).cookie(hr).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"channel":"EMAIL","requestedOn":"%s","referenceNumber":"R-%s","coeNumber":"%s",
                                 "startDate":"2025-01-01","endDate":"2025-12-31","nameInitial":"jd"}
                                """.formatted(LocalDate.now(), coe, coe)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hasPdf").value(true))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(json, "$.id");

        byte[] pdf = mvc.perform(get("/api/hr/coe-requests/" + id + "/pdf").cookie(hr).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE))
                .andExpect(header().string("Content-Disposition", containsString("COE-" + coe + ".pdf")))
                .andReturn().getResponse().getContentAsByteArray();
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));

        mvc.perform(get("/api/hr/coe-requests/" + emp).cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$[0].hasPdf").value(true));
        // Files › COE lists only entries with a saved PDF
        mvc.perform(get("/api/hr/coe-requests").param("q", coe).param("withPdf", "true").cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].hasPdf").value(true));

        mvc.perform(get("/api/hr/coe-requests/" + UUID.randomUUID() + "/pdf").cookie(hr).with(randomIp()))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleting_hidesTheEntry_keepsItsPdf_andItCanBeRestored() throws Exception {
        Cookie hr = login(createUser(Role.HR));
        String emp = addEmployee(hr);
        String coe = "DEL-" + UUID.randomUUID().toString().substring(0, 8);
        String id = log(hr, emp, coe);

        mvc.perform(delete("/api/hr/coe-requests/" + id).cookie(hr).with(csrf()).with(randomIp()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/hr/coe-requests/" + emp).cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/hr/coe-requests").param("q", coe).cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/hr/coe-requests").param("q", coe).param("deleted", "true").cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].deletedAt").isNotEmpty())
                .andExpect(jsonPath("$.content[0].deletedBy").isNotEmpty());
        mvc.perform(get("/api/hr/coe-requests/" + id + "/pdf").cookie(hr).with(randomIp()))
                .andExpect(status().isOk());
        // deleting twice: it's already gone from the log
        mvc.perform(delete("/api/hr/coe-requests/" + id).cookie(hr).with(csrf()).with(randomIp()))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/hr/coe-requests/" + id + "/restore").cookie(hr).with(csrf()).with(randomIp()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/hr/coe-requests/" + emp).cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].coeNumber").value(coe));
        mvc.perform(post("/api/hr/coe-requests/" + id + "/restore").cookie(hr).with(csrf()).with(randomIp()))
                .andExpect(status().isNotFound());
    }

    @Test
    void aDeletedCoeNumber_canBeLoggedAgain_andThenTheOldOneCantBeRestored() throws Exception {
        Cookie hr = login(createUser(Role.HR));
        String emp = addEmployee(hr);
        String coe = "AGAIN-" + UUID.randomUUID().toString().substring(0, 8);
        String first = log(hr, emp, coe);
        mvc.perform(delete("/api/hr/coe-requests/" + first).cookie(hr).with(csrf()).with(randomIp()))
                .andExpect(status().isNoContent());

        String second = log(hr, emp, coe);

        mvc.perform(post("/api/hr/coe-requests/" + first + "/restore").cookie(hr).with(csrf()).with(randomIp()))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/hr/coe-requests/" + second).cookie(hr).with(csrf()).with(randomIp()))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/hr/coe-requests/" + first + "/restore").cookie(hr).with(csrf()).with(randomIp()))
                .andExpect(status().isNoContent());
    }

    @Test
    void theWholeLog_listsEveryone_withThePerson_andIsSearchable() throws Exception {
        Cookie hr = login(createUser(Role.HR));
        String emp = addEmployee(hr);
        String tag = UUID.randomUUID().toString().substring(0, 8);
        mvc.perform(post("/api/hr/coe-requests/" + emp).cookie(hr).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("WALK_IN", LocalDate.now().toString(), "R-" + tag, "ALL-" + tag, "Visa")))
                .andExpect(status().isCreated());

        // found by the COE number, with who it was for
        mvc.perform(get("/api/hr/coe-requests").param("q", "all-" + tag).cookie(hr).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].coeNumber").value("ALL-" + tag))
                .andExpect(jsonPath("$.content[0].employeeNumber").value(emp))
                .andExpect(jsonPath("$.content[0].employeeName").value(org.hamcrest.Matchers.startsWith("Cora Req")))
                .andExpect(jsonPath("$.content[0].employeeId").isNotEmpty())
                .andExpect(jsonPath("$.content[0].loggedBy").isNotEmpty());
        // and by the employee number
        mvc.perform(get("/api/hr/coe-requests").param("q", emp).cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/hr/coe-requests").param("q", "nothing-" + tag).cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void nonStaffCantLogOrList() throws Exception {
        Cookie user = login(createUser(Role.USER));
        mvc.perform(get("/api/hr/coe-requests/anyone").cookie(user).with(randomIp()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/hr/coe-requests").cookie(user).with(randomIp()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/hr/coe-requests/" + UUID.randomUUID() + "/pdf").cookie(user).with(randomIp()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/hr/coe-requests/" + UUID.randomUUID() + "/restore").cookie(user).with(csrf()).with(randomIp()))
                .andExpect(status().isForbidden());
    }
}
