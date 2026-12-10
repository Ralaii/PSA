package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.request.UpdateCoeSettingsRequest;
import com.example.psa.entity.CoeSettings;
import com.example.psa.repository.CoeSettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SettingsServiceTest {
    @Mock CoeSettingsRepository repository;
    @Mock AuditService auditService;
    @Mock RedisCache redisCache;
    @InjectMocks SettingsService service;

    final UUID actorId = UUID.randomUUID();
    CoeSettings row;

    @BeforeEach
    void setUp() {
        row = new CoeSettings();
        row.setId(CoeSettings.ID);
        row.setSignatoryDesignation("Officer-in-Charge");
        row.setOfficeName("NCR Provincial Statistical Office III");
        row.setIssuePlace("Makati City");
        when(repository.findById(CoeSettings.ID)).thenReturn(Optional.of(row));
        // no cache: always load from the repository
        lenient().when(redisCache.getOrLoad(any(), any(), any(), any(), any()))
                .thenAnswer(inv -> inv.<Supplier<?>>getArgument(4).get());
    }

    @Test
    void coeSignatory_worksBeforeANameIsSet() {
        var s = service.coeSignatory();
        assertThat(s.hasSignatory()).isFalse();
        assertThat(s.officeName()).isEqualTo("NCR Provincial Statistical Office III");
    }

    @Test
    void aMissingRow_fallsBackToTheDefaults() {
        when(repository.findById(CoeSettings.ID)).thenReturn(Optional.empty());
        var s = service.getCoeSettings();
        assertThat(s.signatoryName()).isNull();
        assertThat(s.officeName()).isEqualTo("NCR Provincial Statistical Office III");
        assertThat(s.issuePlace()).isEqualTo("Makati City");
    }

    @Test
    void update_savesTrimmedValues_andLogsOnlyChangedFields() {
        when(repository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        var res = service.updateCoeSettings(actorId, new UpdateCoeSettingsRequest(
                "  Juan   Dela Cruz ", "Chief Statistical Specialist", "Officer-in-Charge",
                "NCR Provincial Statistical Office III", "Makati City"));

        assertThat(res.signatoryName()).isEqualTo("Juan Dela Cruz");
        ArgumentCaptor<AuditEntry> audit = ArgumentCaptor.forClass(AuditEntry.class);
        verify(auditService).log(eq(actorId), audit.capture());
        assertThat(audit.getValue().action()).isEqualTo(AuditAction.UPDATE);
        assertThat(audit.getValue().entityType()).isEqualTo("COE_SETTINGS");
        assertThat(audit.getValue().changes()).containsOnlyKeys("signatoryName", "signatoryPosition");
        @SuppressWarnings("unchecked")
        Map<String, Object> name = (Map<String, Object>) audit.getValue().changes().get("signatoryName");
        assertThat(name).containsEntry("from", null).containsEntry("to", "Juan Dela Cruz");
    }

    @Test
    void update_withNoChanges_doesNotSaveOrLog() {
        row.setSignatoryName("Juan Dela Cruz");
        row.setSignatoryPosition("Chief Statistical Specialist");

        service.updateCoeSettings(actorId, new UpdateCoeSettingsRequest(
                "Juan Dela Cruz", "Chief Statistical Specialist", "Officer-in-Charge",
                "NCR Provincial Statistical Office III", "Makati City"));

        verify(repository, never()).saveAndFlush(any());
        verifyNoInteractions(auditService);
    }

    @Test
    void update_clearingDesignation_storesNull() {
        when(repository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        var res = service.updateCoeSettings(actorId, new UpdateCoeSettingsRequest(
                "Juan Dela Cruz", "Chief Statistical Specialist", "  ",
                "NCR Provincial Statistical Office III", "Makati City"));

        assertThat(res.signatoryDesignation()).isNull();
    }
}
