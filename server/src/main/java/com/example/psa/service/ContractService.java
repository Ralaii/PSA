package com.example.psa.service;

import com.example.psa.dto.response.contract.ContractFileResponse;
import com.example.psa.dto.response.contract.EmployeeContractResponse;
import com.example.psa.entity.Document;
import com.example.psa.entity.Employee;
import com.example.psa.enums.DocumentType;
import com.example.psa.exception.ResourceNotFoundException;
import com.example.psa.repository.DocumentRepository;
import com.example.psa.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Employee > View Contract: the contract period on the employee's record and the uploaded
 * contract PDFs, newest first. Uploading a PDF is optional.
 * Uploading and opening them go through the regular document endpoints (type CONTRACT).
 */
@Service
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'HR')")
public class ContractService {
    private final EmployeeRepository employeeRepository;
    private final DocumentRepository documentRepository;

    @Transactional(readOnly = true)
    public EmployeeContractResponse get(UUID employeeId) {
        Employee e = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        List<ContractFileResponse> files = documentRepository.findByPeopleIdAndDeletedAtIsNull(e.getPeople().getId()).stream()
                .filter(d -> d.getType() == DocumentType.CONTRACT)
                .sorted(Comparator.comparing(Document::getUploadedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Document::getFileName, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(ContractFileResponse::from)
                .toList();
        return new EmployeeContractResponse(e.getContractStartDate(), e.getContractEndDate(), files);
    }
}
