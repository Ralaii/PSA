package com.example.psa.integration;

import com.example.psa.entity.Position;
import com.example.psa.enums.Role;
import com.example.psa.repository.PositionRepository;
import com.example.psa.security.RlsContext;
import com.example.psa.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ContractIntegrationTest extends IntegrationTest {
    @Autowired PositionRepository positionRepository;

    private Cookie hr;
    private UUID positionId;
    private String employeeId;
    private String lastName;

    @BeforeEach
    void setUp() throws Exception {
        hr = login(createUser(Role.HR));
        positionId = RlsContext.asSystem(() -> {
            Position p = new Position();
            p.setName("Pos-" + UUID.randomUUID().toString().substring(0, 8));
            return positionRepository.save(p).getId();
        });
        String tag = UUID.randomUUID().toString().substring(0, 8);
        lastName = "Contract" + tag;
        String body = """
                {"firstName":"Cora","lastName":"%s","email":"%s@example.test","employeeNumber":"EMP-%s",
                 "hireDate":"2024-01-15","contractEndDate":"2024-12-31","positionId":"%s"}
                """.formatted(lastName, tag, tag, positionId);
        String json = mvc.perform(post("/api/employees").cookie(hr).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        employeeId = JsonPath.read(json, "$.id");
    }

    private String contract(String start, String end) {
        return """
                {"positionId":"%s","employmentCategory":"CONTRACTUAL","title":"Enumerator",
                 "startDate":"%s","endDate":"%s","trainingStart":"%s","trainingHours":16}
                """.formatted(positionId, start, end, start);
    }

    private ResultActions send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req, String body) throws Exception {
        return mvc.perform(req.cookie(hr).with(csrf()).with(randomIp())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String base() {
        return "/api/employees/" + employeeId + "/contracts";
    }

    @Test
    void theFirstContractComesFromTheEmployeeRecord() throws Exception {
        mvc.perform(get(base()).cookie(hr).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contracts", hasSize(1)))
                .andExpect(jsonPath("$.contracts[0].startDate").value("2024-01-15"))
                .andExpect(jsonPath("$.contracts[0].endDate").value("2024-12-31"))
                .andExpect(jsonPath("$.contracts[0].status").value("END_OF_CONTRACT"));
    }

    @Test
    void addContract_andExtendIt_keepsTheEmployeeRecordOnTheLatestPeriod() throws Exception {
        String json = send(post(base()), contract("2025-01-01", "2025-06-30"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trainingHours").value(16))
                .andReturn().getResponse().getContentAsString();
        String contractId = JsonPath.read(json, "$.id");

        // an extension must start after the contract ends
        send(post(base() + "/" + contractId + "/extensions"), "{\"startDate\":\"2025-06-15\",\"endDate\":\"2025-09-30\"}")
                .andExpect(status().isBadRequest());

        String ext = send(post(base() + "/" + contractId + "/extensions"), "{\"startDate\":\"2025-07-01\",\"endDate\":\"2025-12-31\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentId").value(contractId))
                .andReturn().getResponse().getContentAsString();
        String extensionId = JsonPath.read(ext, "$.id");

        // an extension can't be extended
        send(post(base() + "/" + extensionId + "/extensions"), "{\"startDate\":\"2026-01-01\",\"endDate\":\"2026-03-31\"}")
                .andExpect(status().isBadRequest());

        mvc.perform(get(base()).cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.contractStartDate").value("2025-01-01"))
                .andExpect(jsonPath("$.contractEndDate").value("2025-12-31"))
                .andExpect(jsonPath("$.contracts", hasSize(2)))
                .andExpect(jsonPath("$.contracts[0].effectiveEndDate").value("2025-12-31"))
                .andExpect(jsonPath("$.contracts[0].extensions", hasSize(1)));

        // the contract can't be moved past its extension
        send(put(base() + "/" + contractId), contract("2025-01-01", "2025-07-15"))
                .andExpect(status().isBadRequest());

        // Contracts page: one row per contract, the extension counted
        mvc.perform(get("/api/contracts").param("q", lastName).param("sort", "endDesc").cookie(hr).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].effectiveEndDate").value("2025-12-31"))
                .andExpect(jsonPath("$.content[0].extensionCount").value(1));
    }

    @Test
    void overlappingContractsAreRefused() throws Exception {
        send(post(base()), contract("2024-12-01", "2025-03-31"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("overlap")));
    }

    @Test
    void endBeforeStartIsRefused() throws Exception {
        send(post(base()), contract("2025-03-01", "2025-02-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void nonStaffCantSeeContracts() throws Exception {
        Cookie user = login(createUser(Role.USER));
        mvc.perform(get("/api/contracts").cookie(user).with(randomIp()))
                .andExpect(status().isForbidden());
    }
}
