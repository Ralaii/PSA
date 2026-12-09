package com.example.psa.service;

import com.example.psa.dto.response.contract.ContractEvaluationHistoryResponse;
import com.example.psa.entity.ContractEvaluationHistory;
import com.example.psa.entity.EmploymentContract;
import com.example.psa.entity.User;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.ContractEvaluationHistoryRepository;
import com.example.psa.repository.EmploymentContractRepository;
import com.example.psa.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The history of a contract's remarks and Unsatisfactory tag, for HR and Admins.
 * (The audit log holds the same changes but is for Admins only.)
 */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'HR')")
public class ContractEvaluationHistoryService {
    private final ContractEvaluationHistoryRepository historyRepository;
    private final EmploymentContractRepository contractRepository;
    private final UserRepository userRepository;

    /** Called after every save of the remarks / tag; records what they were set to. */
    @Transactional
    public void record(UUID actorUserId, EmploymentContract c) {
        ContractEvaluationHistory h = new ContractEvaluationHistory();
        h.setContract(c);
        h.setRemarks(c.getRemarks());
        h.setUnsatisfactory(c.isUnsatisfactory());
        h.setUnsatisfactoryReason(c.getUnsatisfactoryReason());
        h.setChangedBy(userRepository.getReferenceById(actorUserId));
        historyRepository.save(h);
    }

    @Transactional(readOnly = true)
    public List<ContractEvaluationHistoryResponse> history(UUID employeeId, UUID contractId) {
        EmploymentContract c = contractRepository.findById(contractId)
                .filter(x -> x.getEmployee().getId().equals(employeeId))
                .orElseThrow(() -> new ResourceNotFoundException("Contract not found."));
        return historyRepository.findByContractIdOrderByChangedAtDesc(c.getId()).stream()
                .map(h -> new ContractEvaluationHistoryResponse(h.getRemarks(), h.isUnsatisfactory(),
                        h.getUnsatisfactoryReason(), displayName(h.getChangedBy()), h.getChangedAt()))
                .toList();
    }

    private static String displayName(User u) {
        if (u == null) return null;
        if (u.getPeople() != null && u.getPeople().getFirstName() != null) {
            return (u.getPeople().getFirstName() + " " + Objects.toString(u.getPeople().getLastName(), "")).trim();
        }
        return u.getUsername();
    }
}
