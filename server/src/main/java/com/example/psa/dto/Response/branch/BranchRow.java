package com.example.psa.dto.response.branch;

import java.util.UUID;

/**
 * A row of Settings > Masterlist > Branches.
 * employees / jobPostings: what points to it, so it can't be deleted (deactivate it instead).
 */
public record BranchRow(UUID id, String name, String location, boolean active,
                        long employees, long jobPostings) {
    public boolean inUse() {
        return employees > 0 || jobPostings > 0;
    }
}
