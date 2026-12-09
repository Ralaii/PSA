package com.example.psa.service;

import com.example.psa.exception.BadRequestException;
import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.response.position.PositionRow;
import com.example.psa.entity.Position;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.repository.PositionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PositionServiceTest {
    @Mock PositionRepository positionRepository;
    @Mock AuditService auditService;
    @Mock RedisCache redisCache;
    @InjectMocks PositionService service;

    final UUID actorId = UUID.randomUUID();
    final UUID id = UUID.randomUUID();

    private Position position(String name) {
        Position p = new Position();
        p.setId(id);
        p.setName(name);
        return p;
    }

    @Test
    void create_returnsExisting_ignoringCaseAndExtraSpaces_withoutAuditing() {
        when(positionRepository.findByNameIgnoreCase("project manager")).thenReturn(Optional.of(position("Project Manager")));

        var res = service.createPosition(actorId, "  project   manager ");

        assertThat(res.id()).isEqualTo(id);
        verify(positionRepository, never()).save(any());
        verifyNoInteractions(auditService);
    }

    @Test
    void create_new_logsCreate() {
        when(positionRepository.findByNameIgnoreCase("Site Supervisor")).thenReturn(Optional.empty());
        when(positionRepository.save(any(Position.class))).thenAnswer(inv -> {
            Position p = inv.getArgument(0);
            p.setId(id);
            return p;
        });

        var res = service.createPosition(actorId, " Site  Supervisor");

        assertThat(res.name()).isEqualTo("Site Supervisor");
        ArgumentCaptor<AuditEntry> audit = ArgumentCaptor.forClass(AuditEntry.class);
        verify(auditService).log(eq(actorId), audit.capture());
        assertThat(audit.getValue().action()).isEqualTo(AuditAction.CREATE);
        assertThat(audit.getValue().entityId()).isEqualTo(id);
    }

    @Test
    void create_rejectsBlankName() {
        assertThatThrownBy(() -> service.createPosition(actorId, "   "))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rename_rejectsNameTakenByAnotherPosition() {
        when(positionRepository.findById(id)).thenReturn(Optional.of(position("Dev")));
        when(positionRepository.existsByNameIgnoreCaseAndIdNot("Software Engineer", id)).thenReturn(true);

        assertThatThrownBy(() -> service.rename(actorId, id, "Software Engineer"))
                .isInstanceOf(DuplicateResourceException.class);
        verifyNoInteractions(auditService);
    }

    @Test
    void rename_savesAndLogsFromTo() {
        Position p = position("Dev");
        when(positionRepository.findById(id)).thenReturn(Optional.of(p));
        when(positionRepository.findRow(id)).thenReturn(Optional.of(new PositionRow(id, "Developer", 2, 1, 0)));

        var row = service.rename(actorId, id, " Developer ");

        assertThat(p.getName()).isEqualTo("Developer");
        assertThat(row.name()).isEqualTo("Developer");
        ArgumentCaptor<AuditEntry> audit = ArgumentCaptor.forClass(AuditEntry.class);
        verify(auditService).log(eq(actorId), audit.capture());
        assertThat(audit.getValue().action()).isEqualTo(AuditAction.UPDATE);
        assertThat(audit.getValue().changes()).containsKey("name");
    }

    @Test
    void delete_refusesPositionInUse() {
        when(positionRepository.findRow(id)).thenReturn(Optional.of(new PositionRow(id, "Dev", 0, 1, 0)));

        assertThatThrownBy(() -> service.delete(actorId, id))
                .isInstanceOf(DuplicateResourceException.class);
        verify(positionRepository, never()).deleteById(any());
    }

    @Test
    void delete_unusedPosition_deletesAndLogs() {
        when(positionRepository.findRow(id)).thenReturn(Optional.of(new PositionRow(id, "test", 0, 0, 0)));

        service.delete(actorId, id);

        verify(positionRepository).deleteById(id);
        verify(auditService).log(eq(actorId), any(AuditEntry.class));
    }
}
