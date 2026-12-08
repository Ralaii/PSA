package com.example.psa.controller;

import com.example.psa.dto.response.contract.EmployeeContractResponse;
import com.example.psa.service.ContractService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/employees/{employeeId}/contracts")
@RequiredArgsConstructor
public class EmployeeContractController {
    private final ContractService contractService;

    @GetMapping
    public EmployeeContractResponse get(@PathVariable UUID employeeId) {
        return contractService.get(employeeId);
    }
}
