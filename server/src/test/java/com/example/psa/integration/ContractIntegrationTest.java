package com.example.psa.integration;

import com.example.psa.entity.Position;
import com.example.psa.entity.Project;
import com.example.psa.enums.Role;
import com.example.psa.repository.PositionRepository;
import com.example.psa.repository.ProjectAssignmentRepository;
import com.example.psa.repository.ProjectRepository;
import com.example.psa.security.RlsContext;
import com.example.psa.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ContractIntegrationTest extends IntegrationTest {
    @Autowired PositionRepository positionRepository;
    @Autowired ProjectRepository projectRepository;
    @Autowired ProjectAssignmentRepository projectAssignmentRepository;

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
                {"positionId":"%s","title":"Enumerator",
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
                .andExpect(jsonPath("$.employmentCategory").value("CONTRACTUAL"))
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
                .andExpect(jsonPath("$.contracts[0].extensions", hasSize(1)))
                // 352 (Jan 15 - Dec 31, 2024, a leap year) + 181 + 184 (the extension), inclusive
                .andExpect(jsonPath("$.serviceLength.days").value(717))
                .andExpect(jsonPath("$.serviceLength.years").value(1))
                .andExpect(jsonPath("$.serviceLength.months").value(11))
                .andExpect(jsonPath("$.serviceLength.remainingDays").value(27));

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
    void unsatisfactoryTag_needsAReason_andWarnsOnRehire() throws Exception {
        String first = JsonPath.read(mvc.perform(get(base()).cookie(hr).with(randomIp()))
                .andReturn().getResponse().getContentAsString(), "$.contracts[0].id");
        String evaluation = base() + "/" + first + "/evaluation";

        send(put(evaluation), "{\"remarks\":\"Late often\",\"unsatisfactory\":true,\"unsatisfactoryReason\":\"  \"}")
                .andExpect(status().isBadRequest());

        send(put(evaluation), "{\"remarks\":\"Late often\",\"unsatisfactory\":true,\"unsatisfactoryReason\":\"Repeated absences\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unsatisfactory").value(true))
                .andExpect(jsonPath("$.unsatisfactoryReason").value("Repeated absences"))
                .andExpect(jsonPath("$.remarks").value("Late often"))
                .andExpect(jsonPath("$.evaluatedBy").isNotEmpty());

        // the rehire warning: every flagged contract with its reason
        mvc.perform(get(base()).cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.rehireFlags", hasSize(1)))
                .andExpect(jsonPath("$.rehireFlags[0].contractId").value(first))
                .andExpect(jsonPath("$.rehireFlags[0].reason").value("Repeated absences"));

        mvc.perform(get("/api/contracts").param("q", lastName).cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.content[0].unsatisfactory").value(true));
        mvc.perform(get("/api/contracts").param("q", lastName).param("unsatisfactory", "true").cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.totalElements").value(1));

        // an Admin can clear it too; the reason goes with it
        Cookie admin = login(createUser(Role.ADMIN));
        mvc.perform(put(evaluation).cookie(admin).with(csrf()).with(randomIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remarks\":\"Late often\",\"unsatisfactory\":false,\"unsatisfactoryReason\":\"Repeated absences\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unsatisfactory").value(false))
                .andExpect(jsonPath("$.unsatisfactoryReason").doesNotExist());
        mvc.perform(get(base()).cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.rehireFlags", hasSize(0)));

        // HR can read the whole history, including the reason after it was cleared
        mvc.perform(get(evaluation + "/history").cookie(hr).with(randomIp()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].unsatisfactory").value(false))
                .andExpect(jsonPath("$[1].unsatisfactory").value(true))
                .andExpect(jsonPath("$[1].unsatisfactoryReason").value("Repeated absences"))
                .andExpect(jsonPath("$[1].changedBy").isNotEmpty());

        // Contracts page: the Unsatisfactory filter (nothing tagged now)
        mvc.perform(get("/api/contracts").param("q", lastName).param("unsatisfactory", "true").cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void extensionsAreEvaluatedOnTheirContract() throws Exception {
        String json = send(post(base()), contract("2025-01-01", "2025-06-30"))
                .andReturn().getResponse().getContentAsString();
        String contractId = JsonPath.read(json, "$.id");
        String ext = send(post(base() + "/" + contractId + "/extensions"), "{\"startDate\":\"2025-07-01\",\"endDate\":\"2025-08-31\"}")
                .andReturn().getResponse().getContentAsString();
        send(put(base() + "/" + JsonPath.read(ext, "$.id") + "/evaluation"), "{\"remarks\":\"x\",\"unsatisfactory\":false}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void savingAContractWithASurvey_addsThePersonToThatProject_once() throws Exception {
        UUID projectId = RlsContext.asSystem(() -> {
            Project p = new Project();
            p.setName("Survey " + lastName);
            p.setDescription("test");
            return projectRepository.save(p).getId();
        });
        String body = """
                {"positionId":"%s","startDate":"2025-01-01","endDate":"2025-06-30","projectIds":["%s"]}
                """.formatted(positionId, projectId);
        String json = send(post(base()), body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projects[0].id").value(projectId.toString()))
                .andReturn().getResponse().getContentAsString();
        String contractId = JsonPath.read(json, "$.id");

        // saving again doesn't add a second membership
        send(put(base() + "/" + contractId), body).andExpect(status().isOk());

        long memberships = RlsContext.asSystem(() -> projectAssignmentRepository.findAll().stream()
                .filter(a -> a.getProject().getId().equals(projectId)
                        && a.getEmployee().getId().toString().equals(employeeId))
                .count());
        org.junit.jupiter.api.Assertions.assertEquals(1, memberships);
    }

    @Test
    void theSurveysEmployeeNumber_goesOnTheMembership_andIsUniqueInThatSurvey() throws Exception {
        UUID projectId = RlsContext.asSystem(() -> {
            Project p = new Project();
            p.setName("Survey " + lastName);
            p.setDescription("test");
            return projectRepository.save(p).getId();
        });
        String withNum = """
                {"positionId":"%s","startDate":"2025-01-01","endDate":"2025-06-30","projectIds":["%s"],
                 "projectEmployeeNums":{"%s":"%s"}}
                """;
        String json = send(post(base()), withNum.formatted(positionId, projectId, projectId, "  LFS-001 "))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String contractId = JsonPath.read(json, "$.id");
        org.junit.jupiter.api.Assertions.assertEquals("LFS-001", membershipNum(projectId, employeeId));

        // editing the contract corrects the number on the existing membership
        send(put(base() + "/" + contractId), withNum.formatted(positionId, projectId, projectId, "LFS-002"))
                .andExpect(status().isOk());
        org.junit.jupiter.api.Assertions.assertEquals("LFS-002", membershipNum(projectId, employeeId));

        // someone else can't take that number in the same survey
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String other = JsonPath.read(send(post("/api/employees"), """
                {"firstName":"Otto","lastName":"Other%s","email":"%s@example.test","employeeNumber":"EMP-%s",
                 "hireDate":"2024-01-15","contractEndDate":"2024-12-31","positionId":"%s"}
                """.formatted(tag, tag, tag, positionId))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
        send(post("/api/employees/" + other + "/contracts"), withNum.formatted(positionId, projectId, projectId, "LFS-002"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("LFS-002")));
    }

    private String membershipNum(UUID projectId, String empId) {
        return RlsContext.asSystem(() -> projectAssignmentRepository.findAll().stream()
                .filter(a -> a.getProject().getId().equals(projectId)
                        && a.getEmployee().getId().toString().equals(empId))
                .map(a -> a.getProjectEmployeeNum())
                .findFirst().orElse(null));
    }

    @Test
    void nonStaffCantSeeContracts() throws Exception {
        Cookie user = login(createUser(Role.USER));
        mvc.perform(get("/api/contracts").cookie(user).with(randomIp()))
                .andExpect(status().isForbidden());
    }

    private void uploadContractFile(String contractId, String fileName) throws Exception {
        mvc.perform(multipart(base() + "/" + contractId + "/file")
                        .file(new MockMultipartFile("file", fileName, "application/pdf", "%PDF-1.7 test".getBytes()))
                        .cookie(hr).with(csrf()).with(randomIp()))
                .andExpect(status().isOk());
    }

    private ResultActions contractFiles(String status) throws Exception {
        return mvc.perform(get("/api/document/documents/contracts").param("q", lastName).param("status", status)
                .cookie(hr).with(randomIp())).andExpect(status().isOk());
    }

    @Test
    void filesContracts_goByTheContractsEndDate_withExtensions_andFallBackToTheFilesExpiry() throws Exception {
        LocalDate today = LocalDate.now();
        String current = JsonPath.read(send(post(base()), contract(today.minusDays(10).toString(), today.plusDays(10).toString()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        uploadContractFile(current, "current.pdf");

        // ends in 10 days: expiring soon, taken from the contract
        contractFiles("expiring")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].fileName").value("current.pdf"))
                .andExpect(jsonPath("$.content[0].endsOn").value(today.plusDays(10).toString()))
                .andExpect(jsonPath("$.content[0].endsFrom").value("CONTRACT"));
        // the Contracts page row points at the file
        mvc.perform(get("/api/contracts").param("q", lastName).param("sort", "endDesc").cookie(hr).with(randomIp()))
                .andExpect(jsonPath("$.content[0].id").value(current))
                .andExpect(jsonPath("$.content[0].fileId").isNotEmpty())
                .andExpect(jsonPath("$.content[1].fileId").doesNotExist());

        // the first contract (2024, from the employee record) has ended
        String first = JsonPath.read(mvc.perform(get(base()).cookie(hr).with(randomIp()))
                .andReturn().getResponse().getContentAsString(), "$.contracts[1].id");
        uploadContractFile(first, "old.pdf");
        contractFiles("expired")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].fileName").value("old.pdf"));

        // an extension to +70 days makes the current one active again
        send(post(base() + "/" + current + "/extensions"),
                "{\"startDate\":\"%s\",\"endDate\":\"%s\"}".formatted(today.plusDays(11), today.plusDays(70)))
                .andExpect(status().isCreated());
        contractFiles("expiring").andExpect(jsonPath("$.totalElements").value(0));
        contractFiles("active")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].endsOn").value(today.plusDays(70).toString()));

        // a contract PDF not attached to any contract goes by its "Expires on"; without one it counts as active
        mvc.perform(multipart("/api/document/documents")
                        .file(new MockMultipartFile("file", "loose.pdf", "application/pdf", "%PDF-1.7 loose".getBytes()))
                        .param("employeeId", employeeId).param("type", "CONTRACT")
                        .param("expiresAt", today.plusDays(5).toString())
                        .cookie(hr).with(csrf()).with(randomIp()))
                .andExpect(status().is2xxSuccessful());
        contractFiles("expiring")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].fileName").value("loose.pdf"))
                .andExpect(jsonPath("$.content[0].endsFrom").value("FILE"));
        contractFiles("").andExpect(jsonPath("$.totalElements").value(3));

        mvc.perform(get("/api/document/documents/contracts").param("status", "soon").cookie(hr).with(randomIp()))
                .andExpect(status().isBadRequest());
    }
}
