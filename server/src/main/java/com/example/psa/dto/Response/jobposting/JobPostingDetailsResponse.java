package com.example.psa.dto.response.jobposting;

import com.example.psa.entity.JobPosting;
import com.example.psa.enums.ApplicationStatus;
import com.example.psa.enums.JobPostingStatus;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

public record JobPostingDetailsResponse(
        UUID id,
        String title,
        JobPostingStatus status,
        String requirements,
        int slots,
        long filledSlots,
        long applicantCount,
        Map<ApplicationStatus, Long> statusCounts,
        Instant postedAt,
        LocalDate startsAt,
        LocalDate closesAt,
        PositionSummary position,
        BranchSummary branch,
        PostedBySummary postedBy
) implements Serializable {
    public record PositionSummary(UUID id, String name) {}
    public record BranchSummary(UUID id, String name, String location) {}
    public record PostedBySummary(UUID id, String username) {}

    public static JobPostingDetailsResponse from(JobPosting p, long filledSlots, long applicantCount,
                                                 Map<ApplicationStatus, Long> statusCounts) {
        return new JobPostingDetailsResponse(
                p.getId(),
                p.getTitle(),
                p.getStatus(),
                p.getRequirements(),
                p.getSlots(),
                filledSlots,
                applicantCount,
                statusCounts,
                p.getPostedAt(),
                p.getStartsAt(),
                p.getClosesAt(),
                new PositionSummary(p.getPosition().getId(), p.getPosition().getName()),
                new BranchSummary(p.getBranch().getId(), p.getBranch().getName(), p.getBranch().getLocation()),
                p.getPostedBy() == null ? null
                        : new PostedBySummary(p.getPostedBy().getId(), p.getPostedBy().getUsername())
        );
    }
}