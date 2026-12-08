package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.entity.Document;
import com.example.psa.repository.DocumentRepository;
import com.example.psa.storage.FileStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrashServiceTest {
    @Mock DocumentRepository documentRepository;
    @Mock FileStorage storage;
    @Mock AuditService auditService;
    @InjectMocks TrashService service;

    final UUID actorId = UUID.randomUUID();

    private Document trashed(String name, String key) {
        Document d = new Document();
        d.setId(UUID.randomUUID());
        d.setFileName(name);
        d.setStoragePath(key);
        d.setDeletedAt(Instant.now().minus(Duration.ofDays(3)));
        return d;
    }

    @Test
    void restore_clearsDeletedFields_andLogsRestore() {
        Document d = trashed("resume.pdf", "people/1/resume.pdf");
        when(documentRepository.findByIdInAndDeletedAtIsNotNull(anyCollection())).thenReturn(List.of(d));

        var res = service.restore(actorId, List.of(d.getId()));

        assertThat(res.count()).isEqualTo(1);
        assertThat(d.getDeletedAt()).isNull();
        ArgumentCaptor<AuditEntry> audit = ArgumentCaptor.forClass(AuditEntry.class);
        verify(auditService).log(eq(actorId), audit.capture());
        assertThat(audit.getValue().action()).isEqualTo(AuditAction.RESTORE);
    }

    @Test
    void purge_deletesRowsAndStoredFiles_andLogsPurge() {
        Document a = trashed("a.pdf", "k/a.pdf");
        Document b = trashed("b.pdf", "k/b.pdf");
        when(documentRepository.findByIdInAndDeletedAtIsNotNull(anyCollection())).thenReturn(List.of(a, b));

        var res = service.purge(actorId, List.of(a.getId(), b.getId()));

        assertThat(res.count()).isEqualTo(2);
        verify(documentRepository).deleteAll(List.of(a, b));
        verify(storage).delete("k/a.pdf");
        verify(storage).delete("k/b.pdf");
        verify(auditService, times(2)).log(eq(actorId), any(AuditEntry.class));
    }

    @Test
    void purge_keepsGoingWhenAStoredFileCantBeDeleted() {
        Document a = trashed("a.pdf", "k/a.pdf");
        Document b = trashed("b.pdf", "k/b.pdf");
        when(documentRepository.findByIdInAndDeletedAtIsNotNull(anyCollection())).thenReturn(List.of(a, b));
        doThrow(new RuntimeException("disk")).when(storage).delete("k/a.pdf");

        service.purge(actorId, List.of(a.getId(), b.getId()));

        verify(storage).delete("k/b.pdf");
    }

    @Test
    void purge_ofIdsNotInTrash_doesNothing() {
        when(documentRepository.findByIdInAndDeletedAtIsNotNull(anyCollection())).thenReturn(List.of());

        var res = service.purge(actorId, List.of(UUID.randomUUID()));

        assertThat(res.count()).isZero();
        verify(documentRepository, never()).deleteAll(any());
        verifyNoInteractions(storage, auditService);
    }

    @Test
    void purgeExpired_usesThe30DayCutoff_andLogsAsSystem() {
        Document old = trashed("old.pdf", "k/old.pdf");
        ArgumentCaptor<Instant> cutoff = ArgumentCaptor.forClass(Instant.class);
        when(documentRepository.findByDeletedAtBefore(cutoff.capture())).thenReturn(List.of(old));

        int n = service.purgeExpired();

        assertThat(n).isEqualTo(1);
        assertThat(Duration.between(cutoff.getValue(), Instant.now()))
                .isBetween(Duration.ofDays(30).minusMinutes(1), Duration.ofDays(30).plusMinutes(1));
        verify(auditService).log(isNull(), any(AuditEntry.class));
        verify(storage).delete("k/old.pdf");
    }
}
