package com.example.psa.controller;

import com.example.psa.dto.response.common.PageResponse;
import com.example.psa.dto.response.contract.ContractListItem;
import com.example.psa.dto.response.contract.ContractStatus;
import com.example.psa.service.ContractService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Contracts page: all contracts, filtered by status and sorted by end date. */
@RestController
@RequestMapping("/api/contracts")
@RequiredArgsConstructor
public class ContractController {
    private final ContractService contractService;

    @GetMapping
    public PageResponse<ContractListItem> list(@RequestParam(required = false) String q,
                                               @RequestParam(required = false) ContractStatus status,
                                               @RequestParam(defaultValue = "false") boolean unsatisfactory,
                                               @RequestParam(defaultValue = "endAsc") String sort,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return contractService.list(q, status, unsatisfactory, sort, page, size);
    }
}
