package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.response.document.DocumentFile;
import com.example.psa.dto.response.document.DocumentResponse;
import com.example.psa.entity.Application;
import com.example.psa.entity.Document;
import com.example.psa.entity.People;
import com.example.psa.enums.DocumentType;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.ApplicationRepository;
import com.example.psa.repository.DocumentRepository;
import com.example.psa.repository.UserRepository;
import com.example.psa.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DocumentService {
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private static final Set<DocumentType> SELF_UPLOADABLE = EnumSet.of(
            DocumentType.RESUME, DocumentType.CERTIFICATE, DocumentType.GOVERNMENT_ID,
            DocumentType.CLEARANCE, DocumentType.MEDICAL, DocumentType.OTHER);

    private final FileStorage storage;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final AuditService auditService;



    @Transactional
    public UUID uploadOwn(UUID userId, DocumentType type, UUID applicationId, MultipartFile file) {
        if (!SELF_UPLOADABLE.contains(type)) {
            throw new IllegalArgumentException("You can't upload this type of document.");
        }

        byte[] data = validatePdf(file);
        People person = personOf(userId);

        Application application = null;
        if (applicationId != null) {
            application = applicationRepository.findById(applicationId)
                    .filter(a -> a.getPeople().getId().equals(person.getId()))   // adjust to your field name
                    .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        }

        String key = "people/" + person.getId() + "/" + type.name().toLowerCase() + "-" + UUID.randomUUID() + ".pdf";
        storage.save(key, data, "application/pdf");

        try {
            Document doc = new Document();
            doc.setPeople(person);
            doc.setApplication(application);
            doc.setType(type);
            doc.setFileName(displayName(file));
            doc.setContentType("application/pdf");
            doc.setStoragePath(key);
            doc.setSizeBytes((long) data.length);
            doc.setUploadedAt(LocalDate.now());

            UUID id = documentRepository.saveAndFlush(doc).getId();
            auditService.log(userId, AuditEntry.of(AuditAction.CREATE, "DOCUMENT", id));
            return id;
        } catch (RuntimeException e) {
            storage.delete(key);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listOwn(UUID userId) {
        return documentRepository.findByPeopleIdAndDeletedAtIsNull(personOf(userId).getId())
                .stream().map(DocumentResponse::from).toList();
    }

    @Transactional
    public DocumentFile downloadOwn(UUID id, UUID userId) {
        Document d = findActive(id);
        if (!d.getPeople().getId().equals(personOf(userId).getId())) {
            throw new ResourceNotFoundException("Document not found");   // 404, not 403
        }
        return read(d, userId);
    }

    @Transactional
    public DocumentFile downloadAny(UUID id, UUID userId) {      // only reachable through /api/hr/**
        return read(findActive(id), userId);
    }

    private Document findActive(UUID id) {
        return documentRepository.findById(id)
                .filter(x -> x.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
    }

    private DocumentFile read(Document d, UUID userId) {
        byte[] bytes = storage.read(d.getStoragePath());
        auditService.log(userId, AuditEntry.of(AuditAction.DOWNLOAD, "DOCUMENT", d.getId()));
        return new DocumentFile(d.getFileName(), bytes);
    }

    private People personOf(UUID userId) {
        People p = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"))
                .getPeople();
        if (p == null) throw new IllegalArgumentException("Complete your profile first.");
        return p;
    }

    private byte[] validatePdf(MultipartFile file) {
        if (file.isEmpty()) throw new IllegalArgumentException("No file uploaded.");
        if (file.getSize() > MAX_BYTES) throw new IllegalArgumentException("File is too large (max 5 MB).");
        try {
            byte[] data = file.getBytes();
            if (data.length < 5 || !new String(data, 0, 5, StandardCharsets.ISO_8859_1).equals("%PDF-")) {
                throw new IllegalArgumentException("Only PDF files are allowed.");
            }
            return data;
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    private String displayName(MultipartFile file) {
        String n = StringUtils.getFilename(StringUtils.cleanPath(
                Objects.requireNonNullElse(file.getOriginalFilename(), "")));
        if (n == null || n.isBlank()) n = "document.pdf";
        return n.length() > 255 ? n.substring(0, 255) : n;
    }
}
