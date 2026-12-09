package com.example.psa.service;

import com.example.psa.exception.BadRequestException;
import com.example.psa.util.LikePattern;
import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.response.document.DocumentFile;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.dto.response.document.DocumentResponse;
import com.example.psa.dto.response.document.FileRowResponse;
import com.example.psa.entity.Application;
import com.example.psa.entity.Document;
import com.example.psa.entity.Employee;
import com.example.psa.entity.People;
import com.example.psa.enums.ApplicationStatus;
import com.example.psa.enums.DocumentType;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.ApplicationRepository;
import com.example.psa.repository.DocumentRepository;
import com.example.psa.repository.EmployeeRepository;
import com.example.psa.repository.UserRepository;
import com.example.psa.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DocumentService {
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    /** "Expiring soon" on the Files page: expires within this many days. */
    static final int EXPIRING_SOON_DAYS = 30;

    private static final Set<DocumentType> SELF_UPLOADABLE = EnumSet.of(
            DocumentType.RESUME, DocumentType.CERTIFICATE, DocumentType.GOVERNMENT_ID,
            DocumentType.CLEARANCE, DocumentType.MEDICAL, DocumentType.OTHER);

    private final FileStorage storage;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditService auditService;



    @Transactional
    public UUID uploadOwn(UUID userId, DocumentType type, UUID applicationId, MultipartFile file) {
        if (!SELF_UPLOADABLE.contains(type)) {
            throw new BadRequestException("You can't upload this type of document.");
        }

        byte[] data = validatePdf(file);
        People person = personOf(userId);

        Application application = null;
        if (applicationId != null) {
            application = applicationRepository.findById(applicationId)
                    .filter(a -> a.getPeople().getId().equals(person.getId()))   // adjust to your field name
                    .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        }

        return store(userId, person, application, type, file, data, null);
    }

    /**
     * Files page: HR/ADMIN upload a file to an employee's record. Any type is allowed,
     * including CONTRACT, which employees can't upload themselves.
     */
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public UUID uploadForEmployee(UUID userId, UUID employeeId, DocumentType type,
                                  LocalDate expiresAt, MultipartFile file) {
        if (type == null) throw new BadRequestException("Choose a document type.");
        if (expiresAt != null && expiresAt.isBefore(LocalDate.now())) {
            throw new BadRequestException("The expiry date is already in the past.");
        }
        byte[] data = validatePdf(file);
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        return store(userId, employee.getPeople(), null, type, file, data, expiresAt);
    }

    /** Saves the file, then the row; removes the file again if the row can't be saved. */
    private UUID store(UUID userId, People person, Application application, DocumentType type,
                       MultipartFile file, byte[] data, LocalDate expiresAt) {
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
            doc.setExpiresAt(expiresAt);

            UUID id = documentRepository.saveAndFlush(doc).getId();
            auditService.log(userId, new AuditEntry(AuditAction.CREATE, "DOCUMENT", id,
                    Map.of("fileName", doc.getFileName(), "type", type.name())));
            return id;
        } catch (RuntimeException e) {
            storage.delete(key);
            throw e;
        }
    }

    /** Files page: every file still in use (not in the Trash), newest first. */
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public PageResponse<FileRowResponse> listFiles(String q, DocumentType type, String expiry, int page, int size) {
        LocalDate today = LocalDate.now();
        boolean anyExpiry = false;
        LocalDate from = LocalDate.of(1, 1, 1), to = LocalDate.of(9999, 12, 31);
        if (expiry == null || expiry.isBlank()) {
            anyExpiry = true;
        } else if ("expired".equals(expiry)) {
            to = today;                                    // expiresAt < today
        } else if ("expiring".equals(expiry)) {
            from = today;                                  // today <= expiresAt < today + 31
            to = today.plusDays(EXPIRING_SOON_DAYS + 1L);
        } else {
            throw new BadRequestException("Unknown expiry filter.");
        }
        String query = LikePattern.contains(q);
        var rows = documentRepository.findFiles(query,
                type == null ? EnumSet.allOf(DocumentType.class) : EnumSet.of(type),
                anyExpiry, from, to,
                PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100)));
        return PageResponse.from(rows.map(FileRowResponse::from));
    }

    /**
     * The applicant removes one of their files: it goes to the Trash (ADMIN can restore it
     * for TrashService.RETENTION). Files of an application that is no longer a draft stay.
     */
    @Transactional
    public void trashOwn(UUID userId, UUID id) {
        Document d = findActive(id);
        if (!d.getPeople().getId().equals(personOf(userId).getId())) {
            throw new ResourceNotFoundException("Document not found");   // 404, not 403
        }
        Application app = d.getApplication();
        if (app != null && app.getStatus() != ApplicationStatus.DRAFT) {
            throw new BadRequestException("This file belongs to a submitted application and can't be removed.");
        }
        moveToTrash(userId, d);
    }

    /** HR/ADMIN remove any file. */
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public void trashAny(UUID userId, UUID id) {
        moveToTrash(userId, findActive(id));
    }

    private void moveToTrash(UUID userId, Document d) {
        d.setDeletedAt(Instant.now());
        d.setDeletedBy(userRepository.getReferenceById(userId));
        auditService.log(userId, new AuditEntry(AuditAction.TRASH, "DOCUMENT", d.getId(),
                Map.of("fileName", d.getFileName())));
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
        if (p == null) throw new BadRequestException("Complete your profile first.");
        return p;
    }

    private byte[] validatePdf(MultipartFile file) {
        if (file.isEmpty()) throw new BadRequestException("No file uploaded.");
        if (file.getSize() > MAX_BYTES) throw new BadRequestException("File is too large (max 5 MB).");
        try {
            byte[] data = file.getBytes();
            if (data.length < 5 || !new String(data, 0, 5, StandardCharsets.ISO_8859_1).equals("%PDF-")) {
                throw new BadRequestException("Only PDF files are allowed.");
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
