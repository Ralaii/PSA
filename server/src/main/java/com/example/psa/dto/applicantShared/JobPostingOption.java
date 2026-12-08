package com.example.psa.dto.applicantShared;

import com.example.psa.entity.JobPosting;

import java.util.UUID;

public record JobPostingOption(
        UUID id,
        String title,
        String sub
) {
    public static JobPostingOption from(JobPosting j) {
        return j == null
                ? null
                : new JobPostingOption(
                        j.getId(),
                        j.getTitle(),
                        j.getBranch().getName()
                );
    }
}