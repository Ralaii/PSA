package com.example.psa.integration;

import com.example.psa.entity.CoeSettings;
import com.example.psa.entity.Position;
import com.example.psa.enums.Role;
import com.example.psa.repository.CoeSettingsRepository;
import com.example.psa.repository.PositionRepository;
import com.example.psa.security.RlsContext;
import com.example.psa.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The single coe_settings row can be lost (data wiped or restored without it): nothing should 500. */
class CoeSettingsMissingRowIntegrationTest extends IntegrationTest {
    @Autowired CoeSettingsRepository coeSettingsRepository;
    @Autowired PositionRepository positionRepository;

    @Test
    void withoutTheRow_settingsShowDefaults_previewStillPrints_andSavingRecreatesIt() throws Exception {
        CoeSettings original = RlsContext.asSystem(() -> coeSettingsRepository.findById(CoeSettings.ID).orElse(null));
        try {
            RlsContext.asSystem(() -> { coeSettingsRepository.deleteAll(); return null; });
            Cookie admin = login(createUser(Role.ADMIN));

            mvc.perform(get("/api/settings/coe").cookie(admin).with(randomIp()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.officeName").value("NCR Provincial Statistical Office III"));

            UUID positionId = RlsContext.asSystem(() -> {
                Position p = new Position();
                p.setName("Pos-" + UUID.randomUUID().toString().substring(0, 8));
                return positionRepository.save(p).getId();
            });
            String tag = UUID.randomUUID().toString().substring(0, 8);
            mvc.perform(post("/api/employees").cookie(admin).with(csrf()).with(randomIp())
                            .contentType(MediaType.APPLICATION_JSON).content("""
                                    {"firstName":"Sid","lastName":"Sig%s","email":"%s@example.test","employeeNumber":"SIG-%s",
                                     "hireDate":"2025-01-06","contractEndDate":"2025-12-31","positionId":"%s"}
                                    """.formatted(tag, tag, tag, positionId)))
                    .andExpect(status().isCreated());
            mvc.perform(post("/api/hr/preview-coe/SIG-" + tag + "/preview").cookie(admin).with(csrf()).with(randomIp())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"referenceNumber\":\"R-1\",\"coeNumber\":\"C-1\"}"))
                    // no signatory yet: the COE prints with a blank line to sign over
                    .andExpect(status().isOk());

            mvc.perform(put("/api/settings/coe").cookie(admin).with(csrf()).with(randomIp())
                            .contentType(MediaType.APPLICATION_JSON).content("""
                                    {"signatoryName":"Juan Dela Cruz","signatoryPosition":"Chief Statistical Specialist",
                                     "officeName":"PSA NCR","issuePlace":"Manila"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.signatoryName").value("Juan Dela Cruz"));
            assertTrue(RlsContext.asSystem(() -> coeSettingsRepository.existsById(CoeSettings.ID)), "saving recreated the row");
        } finally {
            // other tests share this database: put the row back as it was
            RlsContext.asSystem(() -> {
                coeSettingsRepository.deleteAll();
                if (original != null) coeSettingsRepository.save(original);
                return null;
            });
        }
    }
}
