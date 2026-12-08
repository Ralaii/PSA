package com.example.psa.dto.request.applicantHelper;

import com.example.psa.dto.applicantShared.EducationItem;
import com.example.psa.entity.People;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SaveEducationRequest(
        @NotNull @Size(max = 20)
        List<@Valid EducationItem> items
) {
        public void applyTo(People p) {
                p.getEducation().clear();
                for (EducationItem i : items) {
                        if (i.hasRequiredFields()) p.getEducation().add(i.toEntity(p));
                }
        }
}