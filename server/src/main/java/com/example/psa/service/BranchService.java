package com.example.psa.service;

import com.example.psa.dto.response.branch.BranchOption;
import com.example.psa.entity.Branch;
import com.example.psa.repository.BranchRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BranchService {
    private final BranchRepository branchRepository;
    private final RedisCache redisCache;

    /** Branches are only edited in the database, so this relies on the TTL to pick changes up. */
    @Transactional(readOnly = true)
    public List<BranchOption> listActiveBranches() {
        return redisCache.getOrLoad(
                "branches",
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
                .orElseThrow(() -> new EntityNotFoundException("Branch not found."));
        if (!Boolean.TRUE.equals(branch.getActive())) {
            throw new IllegalArgumentException("Branch is inactive.");
        }
        return branch;
    }
}
