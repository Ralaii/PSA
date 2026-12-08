package com.example.psa.dto.request.applicantHelper;

import com.example.psa.entity.Application;
import com.example.psa.entity.JobPosting;
import jakarta.validation.constraints.Size;

import java.util.UUID;

import static com.example.psa.util.Text.clean;

public record SaveInfoRequest(
        UUID jobPostingId,
        boolean previouslyEmployed,
        @Size(max = 5000) String previousEmploymentDetails
) {
    public void applyTo(Application app, JobPosting posting) {
        app.setJobPosting(posting);
        app.setPreviouslyEmployed(previouslyEmployed);
        app.setPreviousEmploymentDetails(previouslyEmployed ? clean(previousEmploymentDetails) : null);
    }
}