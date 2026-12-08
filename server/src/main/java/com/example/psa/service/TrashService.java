package com.example.psa.service;

import com.example.psa.util.LikePattern;
import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.dto.response.document.DocumentFile;
import com.example.psa.dto.response.trash.TrashResultResponse;
import com.example.psa.dto.response.trash.TrashedDocumentResponse;
import com.example.psa.dto.response.trash.TrashedDocumentRow;
import com.example.psa.entity.Document;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.DocumentRepository;
import com.example.psa.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The Trash for documents (ADMIN).
 * Moving to the Trash happens in DocumentService; this restores and deletes for good.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TrashService {
    /** Trashed documents are deleted for good this long after they were trashed. */
    public static final Duration RETENTION = Duration.ofDays(30);
    static final int MAX_PAGE_SIZE = 100;

    private final DocumentRepository documentRepository;
    private final FileStorage storage;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<TrashedDocumentResponse> listDocuments(String q, int page, int size) {
        String query = LikePattern.contains(q);
        var rows = documentRepository.findTrash(query,
                PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE)));
        return PageResponse.from(rows.map(TrashService::toResponse));
    }

    /** Opens a trashed file so an admin can check it before restoring or deleting it. */
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public DocumentFile preview(UUID actorUserId, UUID id) {
        Document d = findTrashed(List.of(id)).stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("That file isn't in the Trash."));
        byte[] bytes = storage.read(d.getStoragePath());
        auditService.log(actorUserId, AuditEntry.of(AuditAction.DOWNLOAD, "DOCUMENT", d.getId()));
        return new DocumentFile(d.getFileName(), bytes);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public TrashResultResponse restore(UUID actorUserId, Collection<UUID> ids) {
        List<Document> docs = findTrashed(ids);
        for (Document d : docs) {
            d.setDeletedAt(null);
            d.setDeletedBy(null);
            auditService.log(actorUserId, new AuditEntry(AuditAction.RESTORE, "DOCUMENT", d.getId(),
                    Map.of("fileName", d.getFileName())));
        }
        return new TrashResultResponse(docs.size());
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public TrashResultResponse purge(UUID actorUserId, Collection<UUID> ids) {
        return new TrashResultResponse(purgeAll(actorUserId, findTrashed(ids), "manual"));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public TrashResultResponse emptyTrash(UUID actorUserId) {
        return new TrashResultResponse(purgeAll(actorUserId, documentRepository.findByDeletedAtIsNotNull(), "emptied"));
    }

    /** For TrashPurgeJob: no signed-in user, so the audit rows show the system as the actor. */
    @Transactional
    public int purgeExpired() {
        Instant cutoff = Instant.now().minus(RETENTION);
        return purgeAll(null, documentRepository.findByDeletedAtBefore(cutoff), "expired");
    }

    // ---- helpers ----

    private List<Document> findTrashed(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        return documentRepository.findByIdInAndDeletedAtIsNotNull(new HashSet<>(ids));
    }

    /**
     * Deletes the rows now and the stored files after the commit, so a rollback never
     * leaves a row pointing at a missing file. A file that fails to delete is only logged.
     */
    private int purgeAll(UUID actorUserId, List<Document> docs, String reason) {
        if (docs.isEmpty()) return 0;
        List<String> keys = docs.stream().map(Document::getStoragePath).filter(Objects::nonNull).toList();

        for (Document d : docs) {
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("fileName", d.getFileName());
            details.put("reason", reason);
            auditService.log(actorUserId, new AuditEntry(AuditAction.PURGE, "DOCUMENT", d.getId(), details));
        }
        documentRepository.deleteAll(docs);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteFiles(keys);
                }
            });
        } else {
            deleteFiles(keys);
        }
        return docs.size();
    }

    private void deleteFiles(List<String> keys) {
        for (String key : keys) {
            try {
                storage.delete(key);
            } catch (RuntimeException e) {
                log.warn("Purged document row but couldn't delete stored file {}", key, e);
            }
        }
    }

    private static TrashedDocumentResponse toResponse(TrashedDocumentRow r) {
        String owner = Stream.of(r.ownerFirstName(), r.ownerLastName())
                .filter(Objects::nonNull).map(String::trim)
                .filter(s -> !s.isEmpty() && !s.equals("-"))
                .collect(Collectors.joining(" "));
        return new TrashedDocumentResponse(
                r.id(),
                r.fileName(),
                r.type(),
                r.sizeBytes(),
                owner.isEmpty() ? null : owner,
                r.deletedBy(),
                r.deletedAt(),
                r.deletedAt().plus(RETENTION)
        );
    }
}
