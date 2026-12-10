package com.example.psa.service;

import com.example.psa.exception.BadRequestException;
import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.pdf.CoeModel;
import com.example.psa.dto.response.settings.CoeSettingsResponse;
import com.example.psa.dto.pdf.CoeProjectLine;
import com.example.psa.dto.pdf.CoeRequest;
import com.example.psa.dto.request.AddProjectMemberRequest;
import com.example.psa.dto.request.CreateJobPostingRequest;
import com.example.psa.dto.request.EndProjectMemberRequest;
import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.dto.response.jobposting.*;
import com.example.psa.entity.*;
import com.example.psa.enums.ApplicationStatus;
import com.example.psa.enums.Gender;
import com.example.psa.enums.JobPostingStatus;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.pdf.CoeLogoResolver;
import tools.jackson.core.type.TypeReference;
import com.example.psa.dto.response.settings.CoeFooterLogoResponse;
import com.example.psa.pdf.PdfRenderer;
import com.example.psa.repository.*;
import com.example.psa.repository.projection.JobPostingSpecs;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class HrService {
    private final EmployeeRepository employeeRepository;
    private final HrRepository hrRepository;
    private final PdfRenderer pdfRenderer;
    private final CoeLogoResolver logoResolver;
    private final ProjectRepository projectRepository;
    private final ProjectAssignmentRepository projectAssignmentRepository;
    private final JobPostingRepository jobPostingRepository;
    private final PositionService positionService;
    private final SettingsService settingsService;
    private final AuditService auditService;
    private final BranchRepository branchRepository;
    private final UserRepository userRepository;
    private final RedisCache redisCache;


//  CREATE/ADD NEW JOBLISTS ON HR SIDE
    @CacheEvict(value = "jobPostingList", allEntries = true)
    @Transactional
    public UUID createJobPost(CreateJobPostingRequest request, UUID userId) {
        if (request.status() == JobPostingStatus.CLOSED) {
            throw new BadRequestException("A new posting can't be created as closed.");
        }

        Position position = positionService.findOrCreate(userId, request.positionName());

        Branch branch = branchRepository.findByIdAndActiveTrue(request.branchId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found or inactive."));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        JobPosting posting = request.toEntity(position, branch);
        posting.setPostedBy(user);
        if (posting.getStatus() == JobPostingStatus.POSTED) {
            posting.setPostedAt(Instant.now());
        }
        redisCache.evictAllAfterCommit("branchMasterlist", "positionMasterlist"); // both count job postings
        return jobPostingRepository.save(posting).getId();
    }

    //  FETCHING JOB POSTING DETAILS ON HR SIDE
    @Transactional(readOnly = true)
    public JobPostingDetailsResponse getJobPostingDetails(UUID id) {
        return redisCache.getOrLoad(
                "jobPostingDetail",
                id.toString(),
                new TypeReference<JobPostingDetailsResponse>() {},
                RedisCache.DETAIL_TTL,
                () -> loadJobPostingDetails(id)
        );
    }

    private JobPostingDetailsResponse loadJobPostingDetails(UUID id) {
        JobPosting posting = jobPostingRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job posting not found"));

        Map<ApplicationStatus, Long> statusCounts = new LinkedHashMap<>();
        for (ApplicationStatus s : ApplicationStatus.values()) {
            if (s != ApplicationStatus.DRAFT) statusCounts.put(s, 0L);
        }
        jobPostingRepository.countByStatus(id)
                .forEach(c -> statusCounts.put(c.status(), c.total()));

        long applicantCount = statusCounts
                .values().stream().mapToLong(Long::longValue).sum();

        long filledSlots = statusCounts
                .getOrDefault(ApplicationStatus.HIRED, 0L);

        return JobPostingDetailsResponse.from(posting, filledSlots, applicantCount, statusCounts);
    }

//  FETCHING APPLICANTS OF A JOB POSTING ON HR SIDE
    @Transactional(readOnly = true)
    public PageResponse<ApplicantResponse> getJobPostingApplicants(
            UUID id, ApplicationStatus status, Pageable pageable) {

        if (status == ApplicationStatus.DRAFT) {
            throw new BadRequestException("Draft applications aren't available.");
        }
        if (!jobPostingRepository.existsById(id)) {
            throw new ResourceNotFoundException("Job posting not found");
        }

        Pageable safe = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), 100));

        return PageResponse.from(jobPostingRepository.findApplicants(id, status, safe));
    }


//  FETCHING JOBLISTS ON HR SIDE
    @Transactional(readOnly = true)
    @Cacheable(
            value = "jobPostingList",
            key = "(#status == null ? 'ALL' : #status) + ':' + #mine + ':' + (#q == null ? '' : #q) + ':' "
                    + "+ (#mine ? #userId : 'shared') + ':' "
                    + "+ #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort"
    )
    public JobPostingListResponse JobList(JobPostingStatus status, boolean mine, String q,
                                       UUID userId, Pageable pageable) {
        Specification<JobPosting> base = JobPostingSpecs.filter(mine, q, userId);
        Specification<JobPosting> spec =
                status == null ? base : base.and(JobPostingSpecs.hasStatus(status));

        Page<JobPostingSummary> page = jobPostingRepository.findAll(spec, pageable)
                .map(JobPostingSummary::from);

        long draft  = jobPostingRepository.count(base.and(JobPostingSpecs.hasStatus(JobPostingStatus.DRAFT)));
        long posted = jobPostingRepository.count(base.and(JobPostingSpecs.hasStatus(JobPostingStatus.POSTED)));
        long closed = jobPostingRepository.count(base.and(JobPostingSpecs.hasStatus(JobPostingStatus.CLOSED)));

        return new JobPostingListResponse(
                PageResponse.from(page),
                new JobPostingCounts(draft + posted + closed, draft, posted, closed));
    }

//  CREATE/ADD PROJECT MEMBER TO AN EXISTING PROJECT
    @Transactional
    public void addProjectMember(UUID projectId, AddProjectMemberRequest request) {
        if (request.employeeId() == null) {
            throw new BadRequestException("Employee is required");
        }

        LocalDate startDate = request.startDate() == null
                ? LocalDate.now()
                : request.startDate();

        if (request.endDate() != null && request.endDate().isBefore(startDate)) {
            throw new BadRequestException("End date is before start date");
        }

        Optional<Employee> employeeOpt = employeeRepository.findById(request.employeeId());
        Optional<Project> projectOpt = projectRepository.findById(projectId);

        if (employeeOpt.isEmpty() || projectOpt.isEmpty()) {
            List<String> missing = new ArrayList<>();
            if (employeeOpt.isEmpty()) missing.add("Employee not found: " + request.employeeId());
            if (projectOpt.isEmpty()) missing.add("Project not found: " + projectId);
            throw new EntityNotFoundException(String.join("; ", missing));
        }

        String projectEmployeeNum = request.projectEmployeeNumOrNull();
        if (projectEmployeeNum != null
                && hrRepository.existsByProject_IdAndProjectEmployeeNum(projectId, projectEmployeeNum)) {
            throw new DuplicateResourceException(
                    "Project employee no. " + projectEmployeeNum + " is already used in this project.");
        }

        ProjectAssignment pa = request.toEntity();
        pa.setEmployee(employeeOpt.get());
        pa.setProject(projectOpt.get());
        pa.setStartDate(startDate);
        hrRepository.save(pa);
        // the project's member list and the employee's project list both show this
        redisCache.evictAllAfterCommit("projectDetail", "employee");
    }

//  REMOVE PROJECT MEMBER
    @Transactional
    public void removeProjectMember(UUID projectId, UUID assignmentId, EndProjectMemberRequest request) {
        ProjectAssignment pa = projectAssignmentRepository.findByIdAndProjectId(assignmentId, projectId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Project assignment not found: " + assignmentId
                ));

        LocalDate endDate = request.endDate();

        if (endDate.isBefore(pa.getStartDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date is before start date");
        }
        pa.setEndDate(endDate);
        redisCache.evictAllAfterCommit("projectDetail", "employee");
    }

//  GENERATE COE
    // not readOnly: the audit log entry is written in this transaction
    @Transactional
    public byte[] generateCoePdf(UUID actorUserId, String employeeNumber, CoeRequest request) {
        Employee emp = employeeRepository.findByEmployeeNumber(employeeNumber)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + employeeNumber));
        RenderedCoe coe = renderCoe(emp, request);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("employeeNumber", emp.getEmployeeNumber());
        details.put("coeNumber", request.coeNumber());
        details.put("referenceNumber", request.referenceNumber());
        details.put("signatory", coe.signatoryName());
        if (coe.footerLogoName() != null) details.put("footerLogo", coe.footerLogoName());
        auditService.log(actorUserId, new AuditEntry(AuditAction.GENERATE, "COE", emp.getId(), details));
        return coe.pdf();
    }

    /** A COE PDF and what went into it (for audit details). */
    record RenderedCoe(byte[] pdf, String signatoryName, String footerLogoName) {}

    /**
     * Builds the COE PDF with today's data, settings and logos. No audit entry: the caller logs what it
     * did with it (preview above, or the COE request log, which saves the file).
     */
    RenderedCoe renderCoe(Employee emp, CoeRequest request) {
        LocalDate from = request.startDate();
        LocalDate to = request.endDate();

        List<CoeProjectLine> projects = hrRepository.findCoeProject(
                emp.getId(),
                from != null ? from : LocalDate.of(1900, 1, 1),
                to != null ? to : LocalDate.of(9999, 12, 31)
        );

        CoeFooterLogoResponse footerLogo = settingsService.resolveFooterLogo(request.footerLogoId());

        CoeModel model = CoeModel.of(
                honorific(emp),
                fullName(emp),
                emp.getPeople().getLastName(),
                request,
                footerLogo == null ? null : footerLogo.image(),
                projects
        );

        CoeSettingsResponse signatory = settingsService.coeSignatory();

        byte[] pdf = pdfRenderer.render("coe", Map.of(
                "coe", model,
                "signatory", signatory,
                "headerLeftLogo", logoResolver.headerLeft(),
                "headerRightLogo", logoResolver.headerRight(),
                "footerQrLogo", logoResolver.footerQr()
        ));
        return new RenderedCoe(pdf, signatory.signatoryName(), footerLogo == null ? null : footerLogo.name());
    }

    private String honorific(Employee emp) {
        Gender g = emp.getPeople().getGender();
        if (g == null) return "";
        return switch (g) {
            case MALE -> "MR.";
            case FEMALE -> "MS.";
        };
    }

    private String fullName(Employee emp) {
        String middleName = emp.getPeople().getMiddleName();
        String middleInitital = (middleName != null && !middleName.isBlank())
                ? middleName.trim().substring(0, 1).toUpperCase() + "."
                : "";

        return Stream.of(emp.getPeople().getFirstName(), middleInitital , emp.getPeople().getLastName())
                .filter(s -> s != null && !s.isBlank())
                .collect(Collectors.joining(" "));
    }
}
