package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.request.contract.ContractEvaluationRequest;
import com.example.psa.dto.request.contract.ContractExtensionRequest;
import com.example.psa.dto.request.contract.ContractRequest;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.dto.response.contract.*;
import com.example.psa.dto.response.document.FileRowResponse;
import com.example.psa.util.LikePattern;
import org.springframework.data.domain.Pageable;
import com.example.psa.entity.Document;
import com.example.psa.entity.Employee;
import com.example.psa.entity.EmploymentContract;
import com.example.psa.entity.Project;
import com.example.psa.entity.ProjectAssignment;
import com.example.psa.entity.User;
import com.example.psa.enums.DocumentType;
import com.example.psa.enums.EmploymentCategory;
import com.example.psa.exception.BadRequestException;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * A person's contracts are the record of their service. Each contract may have extensions (which
 * only move its end date), its own scanned PDF and the survey(s) it covers.
 *
 * Rules:
 * - no two contracts or extensions of one person may share a day;
 * - an extension starts after the contract's current end, and can't itself be extended;
 * - contracts are never deleted, only corrected;
 * - the employee record keeps the latest contract's period, position and category, so the
 *   dashboard, lists and COE that read it stay right.
 */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'HR')")
public class ContractService {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d, yyyy");

    private final EmployeeRepository employeeRepository;
    private final EmploymentContractRepository contractRepository;
    private final DocumentRepository documentRepository;
    private final PositionRepository positionRepository;
    private final ProjectRepository projectRepository;
    private final ProjectAssignmentRepository projectAssignmentRepository;
    private final UserRepository userRepository;
    private final DocumentService documentService;
    private final AuditService auditService;
    private final ContractEvaluationHistoryService evaluationHistory;
    private final RedisCache redisCache;

    // ---- reading ----

    @Transactional(readOnly = true)
    public EmployeeContractResponse get(UUID employeeId) {
        Employee e = findEmployee(employeeId);
        List<EmploymentContract> all = contractRepository.findForEmployee(employeeId);
        LocalDate today = LocalDate.now();

        Set<UUID> linked = all.stream()
                .map(EmploymentContract::getDocument).filter(Objects::nonNull)
                .map(Document::getId).collect(Collectors.toSet());
        List<ContractFileResponse> files = documentRepository.findByPeopleIdAndDeletedAtIsNull(e.getPeople().getId()).stream()
                .filter(d -> d.getType() == DocumentType.CONTRACT && !linked.contains(d.getId()))
                .sorted(Comparator.comparing(Document::getUploadedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Document::getFileName, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(ContractFileResponse::from)
                .toList();

        Map<UUID, List<EmploymentContract>> extensions = extensionsByParent(all);
        List<ContractResponse> contracts = all.stream()
                .filter(c -> !c.isExtension())
                .sorted(Comparator.comparing(EmploymentContract::getStartDate).reversed())
                .map(c -> toResponse(c, extensions.getOrDefault(c.getId(), List.of()), today))
                .toList();
        List<RehireFlag> flags = all.stream()
                .filter(EmploymentContract::isUnsatisfactory)
                .sorted(Comparator.comparing(EmploymentContract::getStartDate).reversed())
                .map(c -> new RehireFlag(c.getId(), c.getTitle(), c.getPosition().getName(),
                        c.getStartDate(), effectiveEnd(c, extensions.getOrDefault(c.getId(), List.of())),
                        c.getUnsatisfactoryReason()))
                .toList();
        var service = ServiceLengthCalculator.of(all.stream()
                .map(c -> new ServiceLengthCalculator.Period(c.getStartDate(), c.getEndDate())).toList(), today);
        return new EmployeeContractResponse(e.getContractStartDate(), e.getContractEndDate(), contracts, files, flags, service);
    }

    /** Contracts page: one row per contract, its period including extensions. */
    @Transactional(readOnly = true)
    public PageResponse<ContractListItem> list(String q, ContractStatus status, boolean unsatisfactoryOnly,
                                               String sort, int page, int size) {
        List<EmploymentContract> all = contractRepository.findAllForList();
        Map<UUID, List<EmploymentContract>> extensions = extensionsByParent(all);
        LocalDate today = LocalDate.now();
        String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);

        Comparator<ContractListItem> byEnd = Comparator.comparing(ContractListItem::effectiveEndDate,
                Comparator.nullsLast(Comparator.naturalOrder()));
        if ("endDesc".equals(sort)) byEnd = byEnd.reversed();

        List<ContractListItem> rows = all.stream()
                .filter(c -> !c.isExtension())
                .map(c -> {
                    List<EmploymentContract> ext = extensions.getOrDefault(c.getId(), List.of());
                    LocalDate end = effectiveEnd(c, ext);
                    Employee e = c.getEmployee();
                    return new ContractListItem(c.getId(), e.getId(), e.getEmployeeNumber(),
                            e.getPeople().getFirstName() + " " + e.getPeople().getLastName(),
                            c.getPosition().getName(), c.getTitle(), c.getStartDate(), c.getEndDate(),
                            end, ext.size(), c.isUnsatisfactory(), ContractStatus.of(end, today),
                            c.getDocument() == null ? null : c.getDocument().getId());
                })
                .filter(r -> status == null || r.status() == status)
                .filter(r -> !unsatisfactoryOnly || r.unsatisfactory())
                .filter(r -> needle.isEmpty() || matches(r, needle))
                .sorted(byEnd.thenComparing(ContractListItem::name, String.CASE_INSENSITIVE_ORDER))
                .toList();

        int safeSize = Math.clamp(size, 1, 100);
        int safePage = Math.max(page, 0);
        int from = Math.min(safePage * safeSize, rows.size());
        int to = Math.min(from + safeSize, rows.size());
        return new PageResponse<>(rows.subList(from, to), safePage, safeSize, rows.size(),
                (rows.size() + safeSize - 1) / safeSize);
    }

    // ---- writing ----

    @Transactional
    public ContractResponse create(UUID actorUserId, UUID employeeId, ContractRequest req) {
        Employee e = findEmployee(employeeId);
        checkTraining(req);
        List<EmploymentContract> all = new ArrayList<>(contractRepository.findForEmployee(employeeId));
        checkNoOverlap(all, null, req.startDate(), req.endDate());

        EmploymentContract c = new EmploymentContract();
        c.setEmployee(e);
        c.setCreatedBy(userRepository.getReferenceById(actorUserId));
        apply(c, req);
        contractRepository.save(c);
        addToSurveys(e, c, req);

        all.add(c);
        syncEmployee(e, all);
        auditService.log(actorUserId, new AuditEntry(AuditAction.CREATE, "CONTRACT", c.getId(), summary(e, c)));
        return toResponse(c, List.of(), LocalDate.now());
    }

    @Transactional
    public ContractResponse update(UUID actorUserId, UUID employeeId, UUID contractId, ContractRequest req) {
        Employee e = findEmployee(employeeId);
        List<EmploymentContract> all = contractRepository.findForEmployee(employeeId);
        EmploymentContract c = findIn(all, contractId);
        if (c.isExtension()) throw new BadRequestException("This is an extension; change its dates instead.");
        checkTraining(req);

        List<EmploymentContract> ext = extensionsByParent(all).getOrDefault(c.getId(), List.of());
        ext.stream().filter(x -> !x.getStartDate().isAfter(req.endDate())).findFirst().ifPresent(x -> {
            throw new BadRequestException("The contract must end before its extension starting "
                    + DAY.format(x.getStartDate()) + ".");
        });
        checkNoOverlap(all, c, req.startDate(), req.endDate());

        apply(c, req);
        addToSurveys(e, c, req);
        syncEmployee(e, all);
        auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE, "CONTRACT", c.getId(), summary(e, c)));
        return toResponse(c, ext, LocalDate.now());
    }

    @Transactional
    public ContractResponse addExtension(UUID actorUserId, UUID employeeId, UUID contractId, ContractExtensionRequest req) {
        Employee e = findEmployee(employeeId);
        List<EmploymentContract> all = new ArrayList<>(contractRepository.findForEmployee(employeeId));
        EmploymentContract parent = findIn(all, contractId);
        if (parent.isExtension()) throw new BadRequestException("An extension can't be extended; extend the contract instead.");
        if (parent.getEndDate() == null) throw new BadRequestException("Set the contract's end date before extending it.");

        List<EmploymentContract> ext = extensionsByParent(all).getOrDefault(parent.getId(), List.of());
        LocalDate currentEnd = effectiveEnd(parent, ext);
        checkExtensionDates(req, currentEnd);
        checkNoOverlap(all, null, req.startDate(), req.endDate());

        EmploymentContract x = new EmploymentContract();
        x.setEmployee(e);
        x.setParent(parent);
        x.setPosition(parent.getPosition());
        x.setEmploymentCategory(EmploymentCategory.CONTRACTUAL);
        x.setStartDate(req.startDate());
        x.setEndDate(req.endDate());
        x.setCreatedBy(userRepository.getReferenceById(actorUserId));
        contractRepository.save(x);

        all.add(x);
        syncEmployee(e, all);
        auditService.log(actorUserId, new AuditEntry(AuditAction.CREATE, "CONTRACT_EXTENSION", x.getId(),
                extensionSummary(e, parent, x)));
        return toResponse(x, List.of(), LocalDate.now());
    }

    @Transactional
    public ContractResponse updateExtension(UUID actorUserId, UUID employeeId, UUID extensionId, ContractExtensionRequest req) {
        Employee e = findEmployee(employeeId);
        List<EmploymentContract> all = contractRepository.findForEmployee(employeeId);
        EmploymentContract x = findIn(all, extensionId);
        if (!x.isExtension()) throw new BadRequestException("This is a contract, not an extension.");

        EmploymentContract parent = x.getParent();
        List<EmploymentContract> before = extensionsByParent(all).getOrDefault(parent.getId(), List.of()).stream()
                .filter(o -> o.getStartDate().isBefore(x.getStartDate())).toList();
        checkExtensionDates(req, effectiveEnd(parent, before));
        checkNoOverlap(all, x, req.startDate(), req.endDate());

        x.setStartDate(req.startDate());
        x.setEndDate(req.endDate());
        syncEmployee(e, all);
        auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE, "CONTRACT_EXTENSION", x.getId(),
                extensionSummary(e, parent, x)));
        return toResponse(x, List.of(), LocalDate.now());
    }

    /**
     * Supervisor remarks and the Unsatisfactory tag. Set on the contract itself (an extension is
     * part of its contract). Clearing the tag clears its reason; the audit log keeps the history.
     */
    @Transactional
    public ContractResponse evaluate(UUID actorUserId, UUID employeeId, UUID contractId, ContractEvaluationRequest req) {
        Employee e = findEmployee(employeeId);
        List<EmploymentContract> all = contractRepository.findForEmployee(employeeId);
        EmploymentContract c = findIn(all, contractId);
        if (c.isExtension()) throw new BadRequestException("Add remarks on the contract, not on its extension.");

        String reason = blankToNull(req.unsatisfactoryReason());
        if (req.unsatisfactory() && reason == null) {
            throw new BadRequestException("Give the reason for tagging this contract Unsatisfactory.");
        }

        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("employeeId", e.getId().toString());
        String remarks = blankToNull(req.remarks());
        if (!Objects.equals(remarks, c.getRemarks())) changes.put("remarks", remarks == null ? "(cleared)" : remarks);
        if (req.unsatisfactory() != c.isUnsatisfactory()) changes.put("unsatisfactory", req.unsatisfactory());
        String newReason = req.unsatisfactory() ? reason : null;
        if (!Objects.equals(newReason, c.getUnsatisfactoryReason()) && newReason != null) {
            changes.put("unsatisfactoryReason", newReason);
        }

        c.setRemarks(remarks);
        c.setUnsatisfactory(req.unsatisfactory());
        c.setUnsatisfactoryReason(newReason);
        c.setEvaluatedBy(userRepository.getReferenceById(actorUserId));
        c.setEvaluatedAt(Instant.now());

        evaluationHistory.record(actorUserId, c);
        auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE, "CONTRACT_EVALUATION", c.getId(), changes));
        return toResponse(c, extensionsByParent(all).getOrDefault(c.getId(), List.of()), LocalDate.now());
    }

    /** Uploads a scan and attaches it; a replaced scan stays among the person's contract files. */
    @Transactional
    public ContractResponse uploadFile(UUID actorUserId, UUID employeeId, UUID contractId, MultipartFile file) {
        Employee e = findEmployee(employeeId);
        List<EmploymentContract> all = contractRepository.findForEmployee(employeeId);
        EmploymentContract c = findIn(all, contractId);
        UUID docId = documentService.uploadForEmployee(actorUserId, employeeId, DocumentType.CONTRACT, null, file);
        return attach(actorUserId, e, all, c, documentRepository.getReferenceById(docId));
    }

    /** Attaches a contract PDF already on the person's record (e.g. one uploaded before contracts existed). */
    @Transactional
    public ContractResponse linkFile(UUID actorUserId, UUID employeeId, UUID contractId, UUID documentId) {
        Employee e = findEmployee(employeeId);
        List<EmploymentContract> all = contractRepository.findForEmployee(employeeId);
        EmploymentContract c = findIn(all, contractId);
        Document d = documentRepository.findById(documentId)
                .filter(x -> x.getDeletedAt() == null && x.getType() == DocumentType.CONTRACT
                        && x.getPeople() != null && x.getPeople().getId().equals(e.getPeople().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Contract file not found."));
        return attach(actorUserId, e, all, c, d);
    }

    private ContractResponse attach(UUID actorUserId, Employee e, List<EmploymentContract> all,
                                    EmploymentContract c, Document d) {
        UUID previous = c.getDocument() == null ? null : c.getDocument().getId();
        c.setDocument(d);
        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("documentId", d.getId().toString());
        if (previous != null) changes.put("replacedDocumentId", previous.toString());
        auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE,
                c.isExtension() ? "CONTRACT_EXTENSION" : "CONTRACT", c.getId(), changes));
        List<EmploymentContract> ext = c.isExtension() ? List.of()
                : extensionsByParent(all).getOrDefault(c.getId(), List.of());
        return toResponse(c, ext, LocalDate.now());
    }

    // ---- rules ----

    private void checkTraining(ContractRequest req) {
        if (req.endDate().isBefore(req.startDate())) {
            throw new BadRequestException("The end date can't be before the start date.");
        }
        if (req.trainingStart() != null && req.trainingEnd() != null && req.trainingEnd().isBefore(req.trainingStart())) {
            throw new BadRequestException("The training end date can't be before its start date.");
        }
    }

    private static void checkExtensionDates(ContractExtensionRequest req, LocalDate currentEnd) {
        if (req.endDate().isBefore(req.startDate())) {
            throw new BadRequestException("The end date can't be before the start date.");
        }
        if (!req.startDate().isAfter(currentEnd)) {
            throw new BadRequestException("An extension must start after the contract ends ("
                    + DAY.format(currentEnd) + ").");
        }
    }

    /** No two of one person's contracts or extensions may share a day; an open end counts as ongoing. */
    private static void checkNoOverlap(List<EmploymentContract> all, EmploymentContract self,
                                       LocalDate start, LocalDate end) {
        LocalDate e1 = end == null ? LocalDate.MAX : end;
        for (EmploymentContract o : all) {
            if (o == self || (self != null && o.getId() != null && o.getId().equals(self.getId()))) continue;
            LocalDate e2 = o.getEndDate() == null ? LocalDate.MAX : o.getEndDate();
            if (!start.isAfter(e2) && !o.getStartDate().isAfter(e1)) {
                String what = o.isExtension() ? "extension" : "contract";
                if (o.getEndDate() == null) {
                    // older records came over without an end date, so they count as still running
                    throw new DuplicateResourceException("These dates overlap the " + what + " that started "
                            + DAY.format(o.getStartDate()) + ", which has no end date. Edit that " + what
                            + " and give it an end date first.");
                }
                throw new DuplicateResourceException("These dates overlap another " + what + " ("
                        + DAY.format(o.getStartDate()) + " to " + DAY.format(o.getEndDate()) + ").");
            }
        }
    }

    /** The employee record follows the latest contract: its period (with extensions), position and category. */
    private void syncEmployee(Employee e, List<EmploymentContract> all) {
        Map<UUID, List<EmploymentContract>> extensions = extensionsByParent(all);
        all.stream()
                .filter(c -> !c.isExtension())
                .max(Comparator.comparing(EmploymentContract::getStartDate))
                .ifPresent(latest -> {
                    e.setContractStartDate(latest.getStartDate());
                    e.setContractEndDate(effectiveEnd(latest, extensions.getOrDefault(latest.getId(), List.of())));
                    e.setPosition(latest.getPosition());
                    e.setEmploymentCategory(latest.getEmploymentCategory());
                });
        redisCache.evictAllAfterCommit("employee", "employeeList", "branchMasterlist", "positionMasterlist");
    }

    /**
     * The person becomes a member of each survey on the contract (as Add Project Member does),
     * for the contract's dates and position, with the employee number that survey gives them.
     * Existing memberships keep their dates and position; a number given here fills in or
     * corrects theirs. A survey taken off a contract keeps its membership (end it from the
     * project if needed).
     */
    private void addToSurveys(Employee e, EmploymentContract c, ContractRequest req) {
        boolean changed = false;
        for (Project p : c.getProjects()) {
            String num = req.projectEmployeeNumFor(p.getId());
            if (num != null && projectAssignmentRepository
                    .existsByProjectIdAndProjectEmployeeNumAndEmployeeIdNot(p.getId(), num, e.getId())) {
                throw new DuplicateResourceException("Project employee no. " + num
                        + " is already used in " + p.getName() + ".");
            }

            List<ProjectAssignment> existing = projectAssignmentRepository.findByEmployeeIdAndProjectId(e.getId(), p.getId());
            if (existing.isEmpty()) {
                ProjectAssignment pa = new ProjectAssignment();
                pa.setEmployee(e);
                pa.setProject(p);
                pa.setProjectEmployeeNum(num);
                pa.setProjectPosition(c.getPosition().getName());
                pa.setStartDate(c.getStartDate());
                pa.setEndDate(c.getEndDate());
                projectAssignmentRepository.save(pa);
                changed = true;
            } else if (num != null) {
                // the number is unique within a project, so only the latest membership carries it
                ProjectAssignment latest = existing.stream()
                        .max(Comparator.comparing(ProjectAssignment::getStartDate)).orElseThrow();
                if (!num.equals(latest.getProjectEmployeeNum())) {
                    latest.setProjectEmployeeNum(num);
                    changed = true;
                }
            }
        }
        if (changed) redisCache.evictAllAfterCommit("projectDetail", "employee");
    }

    private void apply(EmploymentContract c, ContractRequest req) {
        c.setPosition(positionRepository.findById(req.positionId())
                .orElseThrow(() -> new ResourceNotFoundException("Position not found.")));
        c.setEmploymentCategory(EmploymentCategory.CONTRACTUAL); // every contract is Contractual
        c.setTitle(req.title() == null || req.title().isBlank() ? null : req.title().trim());
        c.setStartDate(req.startDate());
        c.setEndDate(req.endDate());
        c.setTrainingStart(req.trainingStart());
        c.setTrainingEnd(req.trainingEnd());
        c.setTrainingHours(req.trainingHours());

        Set<UUID> ids = req.projectIds() == null ? Set.of() : new LinkedHashSet<>(req.projectIds());
        List<Project> projects = projectRepository.findAllById(ids);
        if (projects.size() != ids.size()) throw new ResourceNotFoundException("Survey not found.");
        c.getProjects().clear();
        c.getProjects().addAll(projects);
    }

    // ---- helpers ----

    private Employee findEmployee(UUID id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
    }

    private static EmploymentContract findIn(List<EmploymentContract> all, UUID id) {
        return all.stream().filter(c -> c.getId().equals(id)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Contract not found."));
    }

    /** Extensions grouped by the contract they extend, oldest first. */
    private static Map<UUID, List<EmploymentContract>> extensionsByParent(List<EmploymentContract> all) {
        return all.stream()
                .filter(EmploymentContract::isExtension)
                .sorted(Comparator.comparing(EmploymentContract::getStartDate))
                .collect(Collectors.groupingBy(c -> c.getParent().getId(), Collectors.toList()));
    }

    /** Files › Contracts › Expiring soon: ends within this many days. */
    static final int EXPIRING_SOON_DAYS = 30;

    /**
     * Files › Contracts: contract PDFs not in the Trash, by status. A PDF attached to a contract (or one of
     * its extensions) goes by that contract's end date including extensions; otherwise, or if the contract
     * has no end date, by the "Expires on" typed at upload. No date at all counts as active.
     *
     * @param status "" or null = all, "active", "expiring" (today through 30 days), "expired" (before today)
     */
    @Transactional(readOnly = true)
    public PageResponse<FileRowResponse> listContractFiles(String q, String status, int page, int size) {
        String bucket = status == null ? "" : status.trim().toLowerCase(Locale.ROOT);
        if (!Set.of("", "active", "expiring", "expired").contains(bucket)) {
            throw new BadRequestException("Unknown contract status filter.");
        }
        LocalDate today = LocalDate.now();
        LocalDate soon = today.plusDays(EXPIRING_SOON_DAYS);
        Map<UUID, LocalDate> contractEnds = endDatesByDocument();

        List<FileRowResponse> rows = documentRepository.findFiles(LikePattern.contains(q),
                        EnumSet.of(DocumentType.CONTRACT), true, LocalDate.of(1, 1, 1), LocalDate.of(9999, 12, 31),
                        Pageable.unpaged()).stream()
                .map(r -> {
                    LocalDate fromContract = contractEnds.get(r.id());
                    return fromContract != null
                            ? FileRowResponse.from(r).endingOn(fromContract, "CONTRACT")
                            : FileRowResponse.from(r).endingOn(r.expiresAt(), r.expiresAt() == null ? null : "FILE");
                })
                .filter(r -> switch (bucket) {
                    case "expired" -> r.endsOn() != null && r.endsOn().isBefore(today);
                    case "expiring" -> r.endsOn() != null && !r.endsOn().isBefore(today) && !r.endsOn().isAfter(soon);
                    case "active" -> r.endsOn() == null || r.endsOn().isAfter(soon);
                    default -> true;
                })
                // soonest end first; no end date last
                .sorted(Comparator.comparing(FileRowResponse::endsOn, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(FileRowResponse::fileName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();

        int safeSize = Math.clamp(size, 1, 100);
        int safePage = Math.max(page, 0);
        int from = Math.min(safePage * safeSize, rows.size());
        int to = Math.min(from + safeSize, rows.size());
        return new PageResponse<>(rows.subList(from, to), safePage, safeSize, rows.size(),
                (rows.size() + safeSize - 1) / safeSize);
    }

    /** Attached document id → end date of its contract including extensions (contracts with no end date left out). */
    private Map<UUID, LocalDate> endDatesByDocument() {
        List<EmploymentContract> all = contractRepository.findAllForList();
        Map<UUID, List<EmploymentContract>> extensions = extensionsByParent(all);
        Map<UUID, LocalDate> ends = new HashMap<>();
        for (EmploymentContract c : all) {
            if (c.getDocument() == null) continue;
            EmploymentContract root = c.isExtension() ? c.getParent() : c;
            LocalDate end = effectiveEnd(root, extensions.getOrDefault(root.getId(), List.of()));
            if (end != null) ends.merge(c.getDocument().getId(), end, (a, b) -> a.isAfter(b) ? a : b);
        }
        return ends;
    }

    private static LocalDate effectiveEnd(EmploymentContract c, List<EmploymentContract> extensions) {
        LocalDate end = c.getEndDate();
        for (EmploymentContract x : extensions) {
            if (end == null || (x.getEndDate() != null && x.getEndDate().isAfter(end))) end = x.getEndDate();
        }
        return end;
    }

    private static ContractResponse toResponse(EmploymentContract c, List<EmploymentContract> extensions, LocalDate today) {
        LocalDate end = c.isExtension() ? c.getEndDate() : effectiveEnd(c, extensions);
        return new ContractResponse(
                c.getId(),
                c.isExtension() ? c.getParent().getId() : null,
                c.getTitle(),
                c.getPosition().getId(),
                c.getPosition().getName(),
                c.getEmploymentCategory(),
                c.getStartDate(),
                c.getEndDate(),
                end,
                ContractStatus.of(end, today),
                c.getTrainingStart(),
                c.getTrainingEnd(),
                c.getTrainingHours(),
                c.getProjects().stream().map(ContractProjectRef::from)
                        .sorted(Comparator.comparing(ContractProjectRef::name, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                        .toList(),
                c.getDocument() == null ? null : ContractFileResponse.from(c.getDocument()),
                c.getCreatedAt(),
                c.getRemarks(),
                c.isUnsatisfactory(),
                c.getUnsatisfactoryReason(),
                displayName(c.getEvaluatedBy()),
                c.getEvaluatedAt(),
                extensions.stream().map(x -> toResponse(x, List.of(), today)).toList());
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String displayName(User u) {
        if (u == null) return null;
        if (u.getPeople() != null && u.getPeople().getFirstName() != null) {
            return (u.getPeople().getFirstName() + " " + Objects.toString(u.getPeople().getLastName(), "")).trim();
        }
        return u.getUsername();
    }

    private static boolean matches(ContractListItem r, String needle) {
        return contains(r.name(), needle) || contains(r.employeeNumber(), needle)
                || contains(r.positionName(), needle) || contains(r.title(), needle);
    }

    private static boolean contains(String s, String needle) {
        return s != null && s.toLowerCase(Locale.ROOT).contains(needle);
    }

    private static Map<String, Object> summary(Employee e, EmploymentContract c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("employeeId", e.getId().toString());
        m.put("position", c.getPosition().getName());
        m.put("category", c.getEmploymentCategory().name());
        m.put("startDate", String.valueOf(c.getStartDate()));
        m.put("endDate", String.valueOf(c.getEndDate()));
        if (c.getTitle() != null) m.put("title", c.getTitle());
        if (!c.getProjects().isEmpty()) {
            m.put("surveys", c.getProjects().stream().map(Project::getName).toList());
        }
        if (c.getTrainingStart() != null) m.put("trainingStart", String.valueOf(c.getTrainingStart()));
        if (c.getTrainingEnd() != null) m.put("trainingEnd", String.valueOf(c.getTrainingEnd()));
        if (c.getTrainingHours() != null) m.put("trainingHours", c.getTrainingHours());
        return m;
    }

    private static Map<String, Object> extensionSummary(Employee e, EmploymentContract parent, EmploymentContract x) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("employeeId", e.getId().toString());
        m.put("contractId", parent.getId().toString());
        m.put("startDate", String.valueOf(x.getStartDate()));
        m.put("endDate", String.valueOf(x.getEndDate()));
        return m;
    }
}
