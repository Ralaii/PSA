package com.example.psa.service;

import com.example.psa.audit.AuditAction;
import com.example.psa.audit.AuditEntry;
import com.example.psa.dto.response.position.PositionOption;
import com.example.psa.dto.response.position.PositionRow;
import com.example.psa.entity.Position;
import com.example.psa.exception.DuplicateResourceException;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.PositionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PositionService {
    private final PositionRepository positionRepository;
    private final AuditService auditService;
    private final RedisCache redisCache;

    @Transactional(readOnly = true)
    public List<PositionOption> listPositions() {
        return redisCache.getOrLoad(
                "positions",
                "all",
                new TypeReference<List<PositionOption>>() {},
                RedisCache.REFERENCE_TTL,
                () -> positionRepository.findAll(Sort.by("name")).stream()
                        .map(PositionOption::from)
                        .toList()
        );
    }

    /** Settings > Positions: every position with how much uses it. */
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public List<PositionRow> masterlist() {
<<<<<<< HEAD
        // usage counts also change with employees, contracts and job postings; those writes evict it too
        return redisCache.getOrLoad(
                "positionMasterlist",
                "all",
                new TypeReference<List<PositionRow>>() {},
                RedisCache.REFERENCE_TTL,
                positionRepository::findMasterlist
        );
=======
        return positionRepository.findMasterlist();
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
    }

    /** "+ Add position" from a form. Returns the existing position when the name is already taken. */
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public PositionOption createPosition(UUID actorUserId, String name) {
        return PositionOption.from(findOrCreate(actorUserId, name));
    }

    /**
     * The position with this name (case and extra spaces ignored), created if there is none.
     * Only a newly created position is written to the audit log.
     */
    @Transactional
    public Position findOrCreate(UUID actorUserId, String rawName) {
        String name = normalize(rawName);
        return positionRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> {
                    Position p = new Position();
                    p.setName(name);
                    Position saved = positionRepository.save(p);
                    auditService.log(actorUserId,
                            new AuditEntry(AuditAction.CREATE, "POSITION", saved.getId(), Map.of("name", name)));
<<<<<<< HEAD
                    redisCache.evictAllAfterCommit("positions", "positionMasterlist");
=======
                    redisCache.evictAllAfterCommit("positions");
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
                    return saved;
                });
    }

    /** Fixes a typo or retitles a position; everyone holding it shows the new name. */
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public PositionRow rename(UUID actorUserId, UUID id, String rawName) {
        Position p = positionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Position not found."));
        String name = normalize(rawName);
        if (name.equals(p.getName())) return positionRepository.findRow(id).orElseThrow();

        if (positionRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("A position named \"" + name + "\" already exists.");
        }
        Map<String, Object> change = new LinkedHashMap<>();
        change.put("from", p.getName());
        change.put("to", name);
        p.setName(name);
        positionRepository.saveAndFlush(p);

        auditService.log(actorUserId, new AuditEntry(AuditAction.UPDATE, "POSITION", id, Map.of("name", change)));
<<<<<<< HEAD
        redisCache.evictAllAfterCommit("positions", "positionMasterlist", "employee", "employeeList", "projectDetail");
=======
        redisCache.evictAllAfterCommit("positions", "employee", "employeeList", "projectDetail");
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
        return positionRepository.findRow(id).orElseThrow();
    }

    /** Only a position nothing points to can be deleted; one in use should be renamed instead. */
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public void delete(UUID actorUserId, UUID id) {
        PositionRow row = positionRepository.findRow(id)
                .orElseThrow(() -> new ResourceNotFoundException("Position not found."));
        if (row.inUse()) {
            throw new DuplicateResourceException(
                    "\"" + row.name() + "\" is still used by employees, contracts or job postings, so it can't be deleted.");
        }
        positionRepository.deleteById(id);
        auditService.log(actorUserId, new AuditEntry(AuditAction.DELETE, "POSITION", id, Map.of("name", row.name())));
<<<<<<< HEAD
        redisCache.evictAllAfterCommit("positions", "positionMasterlist");
=======
        redisCache.evictAllAfterCommit("positions");
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
    }

    static String normalize(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Position name is required.");
        }
        String n = name.trim().replaceAll("\s+", " ");
        if (n.length() > 255) throw new IllegalArgumentException("Position name is too long.");
        return n;
    }
}
