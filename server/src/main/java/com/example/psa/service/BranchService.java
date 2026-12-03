package com.example.psa.service;

import com.example.psa.dto.response.branch.BranchOption;
import com.example.psa.repository.BranchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BranchService {
    private final BranchRepository branchRepository;

    @Transactional(readOnly = true)
    public List<BranchOption> listActiveBranches() {
        return branchRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(BranchOption::from)
                .toList();
    }
}
