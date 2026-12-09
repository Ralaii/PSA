package com.example.psa.dto.response.contract;

import com.example.psa.entity.Project;

import java.util.UUID;

public record ContractProjectRef(UUID id, String name, String projectNumber) {
    public static ContractProjectRef from(Project p) {
        return new ContractProjectRef(p.getId(), p.getName(), p.getProjectNumber());
    }
}
