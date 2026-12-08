package com.example.psa.dto.request.applicantHelper;

import com.example.psa.entity.Application;
import jakarta.validation.constraints.Size;

import static com.example.psa.util.Text.clean;

public record SaveCoverLetterRequest(
        @Size(max = 10000)
        String coverLetter
) {
        public void applyTo(Application app) {
                app.setCoverLetter(clean(coverLetter));
        }
}