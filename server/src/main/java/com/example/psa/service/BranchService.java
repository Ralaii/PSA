package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditDiff;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.request.BranchRequest;
import com.example.psa.dto.response.branch.BranchOption;
<<<<<<< HEAD
import com.example.psa.dto.response.branch.BranchRow;
import com.example.psa.entity.Branch;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.exception.ResourceNotFoundException;
=======
import com.example.psa.entity.Branch;
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
import com.example.psa.repository.BranchRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;

import java.util.LinkedHashMap;
import java.util.List;
<<<<<<< HEAD
import java.util.Map;
import java.util.Set;
=======
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BranchService {
<<<<<<< HEAD
    private static final String ENTITY = "BRANCH";
    private static final String NOT_FOUND = "Branch not found.";
    /** Dropdown (active branches) and the masterlist with usage counts. */
    static final String OPTIONS_CACHE = "branches";
    static final String MASTERLIST_CACHE = "branchMasterlist";

    private final BranchRepository branchRepository;
    private final AuditService auditService;
    private final RedisCache redisCache;

    /** Branch dropdowns: active branches only. Evicted on every masterlist change. */
    @Transactional(readOnly = true)
    public List<BranchOption> listActiveBranches() {
        return redisCache.getOrLoad(
                OPTIONS_CACHE,
=======
    private final BranchRepository branchRepository;
    private final RedisCache redisCache;

    /** Branches are only edited in the database, so this relies on the TTL to pick changes up. */
    @Transactional(readOnly = true)
    public List<BranchOption> listActiveBranches() {
        return redisCache.getOrLoad(
                "branches",
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
                "active",
                new TypeReference<List<BranchOption>>() {},
                RedisCache.REFERENCE_TTL,
                () -> branchRepository.findByActiveTrueOrderByNameAsc().stream()
                        .map(BranchOption::from)
                        .toList()
        );
    }

    /** The branch to assign someone to: it must exist and be active. */
    @Transactional(readOnly = true)
    public Branch getActiveBranch(UUID id) {
        Branch branch = branchRepository.findById(id)
<<<<<<< HEAD
                .orElseThrow(() -> new EntityNotFoundException(NOT_FOUND));
=======
                .orElseThrow(() -> new EntityNotFoundException("Branch not found."));
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
        if (!Boolean.TRUE.equals(branch.getActive())) {
            throw new IllegalArgumentException("Branch is inactive.");
        }
        return branch;
<<<<<<< HEAD
    }

    // ---- Settings > Masterlist > Branches (Admin only) ----

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<BranchRow> masterlist() {
        // usage counts also change with employees and job postings; those writes evict it too
        return redisCache.getOrLoad(
                MASTERLIST_CACHE,
                "all",
                new TypeReference<List<BranchRow>>() {},
                RedisCache.REFERENCE_TTL,
                branchRepository::findMasterlist
        );
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public BranchRow create(UUID actorUserId, BranchRequest req) {
        String name = normalize(req.name());
        if (branchRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A branch named \"" + name + "\" already exists.");
        }
        Branch b = new Branch();
        b.setName(name);
        b.setLocation(optional(req.location()));
        b.setActive(true);
        b = branchRepository.saveAndFlush(b);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("name", name);
        if (b.getLocation() != null) details.put("location", b.getLocation());
        auditService.log(actorUserId, new AuditEntry(AuditAction.CREATE, ENTITY, b.getId(), details));
        redisCache.evictAllAfterCommit(OPTIONS_CACHE, MASTERLIST_CACHE);
        return row(b.getId());
    }

    /** Rename or change the location; employees on this branch show the new name. */
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public BranchRow update(UUID actorUserId, UUID id, BranchRequest req) {
        Branch b = find(id);
        String name = normalize(req.name());
        if (branchRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("A branch named \"" + name + "\" already exists.");
        }
        Snapshot before = Snapshot.of(b);
        b.setName(name);
        b.setLocation(optional(req.location()));

        Map<String, Object> changes = AuditDiff.between(before, Snapshot.of(b), Set.of());
        if (changes.isEmpty()) return row(id);

        branchRepository.saveAndFlush(b);
        auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE, ENTITY, id, changes));
        // employee and job posting details show the branch
        redisCache.evictAllAfterCommit(OPTIONS_CACHE, MASTERLIST_CACHE, "employee", "jobPostingDetail");
        return row(id);
    }

    /** Inactive branches leave the dropdowns; employees already on one keep it. */
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public BranchRow setActive(UUID actorUserId, UUID id, boolean active) {
        Branch b = find(id);
        if (Boolean.valueOf(active).equals(b.getActive())) return row(id);

        Snapshot before = Snapshot.of(b);
        b.setActive(active);
        branchRepository.saveAndFlush(b);
        auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE, ENTITY, id,
                AuditDiff.between(before, Snapshot.of(b), Set.of())));
        redisCache.evictAllAfterCommit(OPTIONS_CACHE, MASTERLIST_CACHE);
        return row(id);
    }

    /** Only a branch nothing points to can be deleted; one in use should be deactivated. */
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(UUID actorUserId, UUID id) {
        BranchRow row = row(id);
        if (row.inUse()) {
            throw new DuplicateResourceException(
                    "\"" + row.name() + "\" is still used by employees or job postings, so it can't be deleted. Deactivate it instead.");
        }
        branchRepository.deleteById(id);
        auditService.log(actorUserId, new AuditEntry(AuditAction.DELETE, ENTITY, id, Map.of("name", row.name())));
        redisCache.evictAllAfterCommit(OPTIONS_CACHE, MASTERLIST_CACHE);
    }

    private Branch find(UUID id) {
        return branchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
    }

    private BranchRow row(UUID id) {
        return branchRepository.findRow(id)
                .orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
    }

    static String normalize(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Branch name is required.");
        }
        String n = name.trim().replaceAll("\\s+", " ");
        if (n.length() > 255) throw new IllegalArgumentException("Branch name is too long.");
        return n;
    }

    private static String optional(String s) {
        if (s == null) return null;
        String t = s.trim().replaceAll("\\s+", " ");
        return t.isEmpty() ? null : t;
    }

    /** The audited fields of a branch. Public: AuditDiff reads it by reflection from another package. */
    public record Snapshot(String name, String location, Boolean active) {
        static Snapshot of(Branch b) {
            return new Snapshot(b.getName(), b.getLocation(), b.getActive());
        }
=======
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
    }
}
