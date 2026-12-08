package com.example.psa.dto.response.position;

import java.util.UUID;

/**
 * A row of Settings > Positions.
 * employees: current employees with this position.
 * contracts / jobPostings: history that points to it, so it can't be deleted.
 */
public record PositionRow(UUID id, String name, long employees, long contracts, long jobPostings) {
    public boolean inUse() {
        return employees > 0 || contracts > 0 || jobPostings > 0;
    }
}
