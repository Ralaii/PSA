package com.example.psa.controller;

import com.example.psa.dto.response.branch.BranchOption;
import com.example.psa.service.BranchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Branch dropdowns for any signed-in user. Managing branches: AdminBranchController. */
@RestController
@RequestMapping("/api/branch")
@RequiredArgsConstructor
public class BranchController {
    private final BranchService branchService;

    @GetMapping("/active")
    public List<BranchOption> getBranches(){
        return branchService.listActiveBranches();
    }
}
