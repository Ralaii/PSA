package com.example.psa.service;

import com.example.psa.exception.BadRequestException;
import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.applicantShared.JobPostingOption;
import com.example.psa.dto.request.applicantHelper.*;
import com.example.psa.entity.*;
import com.example.psa.enums.AddressType;
import com.example.psa.enums.ApplicationStatus;
import com.example.psa.enums.JobPostingStatus;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.ApplicationRepository;
import com.example.psa.repository.JobPostingRepository;
import com.example.psa.repository.PeopleRepository;
import com.example.psa.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.example.psa.dto.applicant.ApplicationFormResponse;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import static com.example.psa.util.Text.clean;

@Service
@RequiredArgsConstructor
public class ApplicationFormService {
    private static final ZoneId PH = ZoneId.of("Asia/Manila");
    private static final Pattern EMAIL = Pattern.compile("^\\S+@\\S+\\.\\S+$");

    private final UserRepository userRepository;
    private final PeopleRepository peopleRepository;
    private final ApplicationRepository applicationRepository;
    private final JobPostingRepository jobPostingRepository;
    private final AuditService auditService;
    private final RedisCache redisCache;

    // ---------- load ----------
    @Transactional
    public ApplicationFormResponse getForm(UUID userId) {
        People p = personOf(userId);
        Application app = currentOf(p).orElseGet(() -> newDraft(p));
        return ApplicationFormResponse.from(p, app);
    }

    @Transactional(readOnly = true)
    public List<JobPostingOption> findOpenPostings() {
        return jobPostingRepository.findOpen(today()).stream().map(JobPostingOption::from).toList();
    }

    // ---------- section saves (lenient: drafts may be incomplete) ----------
    @Transactional
    public void savePersonal(UUID userId, SavePersonalRequest r) {
        r.applyTo(editablePerson(userId));
    }

    @Transactional
    public void saveInfo(UUID userId, SaveInfoRequest r) {
        People p = editablePerson(userId);
        Application app = draftOf(p);
        JobPosting posting = r.jobPostingId() == null ? null : pickPosting(p, app, r.jobPostingId());
        r.applyTo(app, posting);
    }

    @Transactional
    public void saveContact(UUID userId, SaveContactRequest r) {
        People p = editablePerson(userId);
        String email = clean(r.email());
        if (email != null && peopleRepository.existsByEmailIgnoreCaseAndIdNot(email, p.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That email is already in use.");
        }
        r.applyTo(p);
    }

    @Transactional
    public void saveCoverLetter(UUID userId, SaveCoverLetterRequest r) {
        People p = editablePerson(userId);
        r.applyTo(draftOf(p));
    }

    @Transactional
    public void saveWorkHistory(UUID userId, SaveWorkHistoryRequest r) {
        r.applyTo(editablePerson(userId));
    }

    @Transactional
    public void saveEducation(UUID userId, SaveEducationRequest r) {
        r.applyTo(editablePerson(userId));
    }

    // ---------- submit (strict) ----------
    @Transactional
    public void submit(UUID userId) {
        People p = personOf(userId);
        Application app = applicationRepository.findByPeopleIdAndStatus(p.getId(), ApplicationStatus.DRAFT)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "Your application was already submitted."));

        List<String> missing = new ArrayList<>();
        if (clean(p.getFirstName()) == null) missing.add("first name");
        if (clean(p.getLastName()) == null) missing.add("last name");
        if (app.getJobPosting() == null) missing.add("position");
        PeopleAddress a = presentAddress(p).orElse(null);
        if (a == null || clean(a.getCityMunicipality()) == null) missing.add("city/municipality");
        if (a == null || clean(a.getProvince()) == null) missing.add("province");
        if (clean(p.getEmail()) == null) missing.add("email");
        if (clean(p.getPhoneNum()) == null) missing.add("contact number");
        if (!missing.isEmpty()) {
            throw new BadRequestException("Please complete: " + String.join(", ", missing) + ".");
        }

        if (!EMAIL.matcher(p.getEmail()).matches()
                || (p.getAltEmail() != null && !EMAIL.matcher(p.getAltEmail()).matches())) {
            throw new BadRequestException("Enter a valid email address.");
        }
        JobPosting posting = app.getJobPosting();
        if (!isOpen(posting, today())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The position \"" + posting.getTitle() + "\" you were applying for is no longer available.");
        }
        for (PeopleWorkHistory w : p.getWorkHistories()) {
            if (w.getEndDate() != null && w.getEndDate().isBefore(w.getStartDate())) {
                throw new BadRequestException("A work history entry ends before it starts.");
            }
        }
        int thisYear = today().getYear();
        for (PeopleEducation e : p.getEducation()) {
            if (e.getYearFrom() < 1900 || e.getYearFrom() > thisYear
                    || (e.getYearTo() != null && e.getYearTo() < e.getYearFrom())) {
                throw new BadRequestException("Check the years in your education entries.");
            }
        }

        app.setStatus(ApplicationStatus.SUBMITTED);
        app.setSubmittedAt(Instant.now());
        redisCache.evictAllAfterCommit("jobPostingDetail");
        auditService.log(userId, AuditEntry.of(AuditAction.SUBMIT, "APPLICATION", app.getId()));
    }

    // ---------- helpers ----------
    private People personOf(UUID userId) {
        People p = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"))
                .getPeople();
        if (p == null) throw new BadRequestException("Complete your profile first.");
        return p;
    }

    // the form is locked once the application was submitted and no new draft exists
    private People editablePerson(UUID userId) {
        People p = personOf(userId);
        boolean hasDraft = applicationRepository.existsByPeopleIdAndStatus(p.getId(), ApplicationStatus.DRAFT);
        if (!hasDraft && applicationRepository.existsByPeopleIdAndStatusNot(p.getId(), ApplicationStatus.DRAFT)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Your application was already submitted and can't be edited.");
        }
        return p;
    }

    // the draft if there is one, otherwise the latest application (shown read-only)
    private Optional<Application> currentOf(People p) {
        Optional<Application> draft = applicationRepository.findByPeopleIdAndStatus(p.getId(), ApplicationStatus.DRAFT);
        return draft.isPresent() ? draft : applicationRepository.findFirstByPeopleIdOrderByUpdatedAtDesc(p.getId());
    }

    private Application draftOf(People p) {
        return applicationRepository.findByPeopleIdAndStatus(p.getId(), ApplicationStatus.DRAFT)
                .orElseGet(() -> newDraft(p));
    }

    private Application newDraft(People p) {
        Application a = new Application();
        a.setPeople(p);
        a.setStatus(ApplicationStatus.DRAFT);
        return applicationRepository.save(a);
    }

    private Optional<PeopleAddress> presentAddress(People p) {
        return p.getAddresses().stream().filter(x -> x.getAddressType() == AddressType.PRESENT).findFirst();
    }

    private boolean isOpen(JobPosting j, LocalDate today) {
        return j.getStatus() == JobPostingStatus.POSTED
                && (j.getStartsAt() == null || !j.getStartsAt().isAfter(today))
                && (j.getClosesAt() == null || !j.getClosesAt().isBefore(today));
    }

    private LocalDate today() { return LocalDate.now(PH); }

    private JobPosting pickPosting(People p, Application app, UUID postingId) {
        JobPosting posting = jobPostingRepository.findById(postingId)
                .orElseThrow(() -> new ResourceNotFoundException("Position not found"));
        if (!isOpen(posting, today())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The position \"" + posting.getTitle() + "\" is no longer available.");
        }
        if (applicationRepository.existsByPeopleIdAndJobPostingIdAndIdNot(p.getId(), posting.getId(), app.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already applied for this position.");
        }
        return posting;
    }
}