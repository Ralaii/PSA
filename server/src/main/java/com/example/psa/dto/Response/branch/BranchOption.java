package com.example.psa.dto.response.branch;

import com.example.psa.entity.Branch;

import java.util.UUID;

public record BranchOption(
        UUID id,
        String name)
{
    public static BranchOption from(Branch b) {
        String label = (b.getName() != null && !b.getName().isEmpty())
                ? b.getName()
                : b.getLocation();
        return new BranchOption(b.getId(), label);
    }
}
