package com.example.psa.dto.request.applicantHelper;

import com.example.psa.entity.People;
import jakarta.validation.constraints.Size;

import static com.example.psa.util.Text.clean;

public record SavePersonalRequest(
        @Size(max = 255) String firstName,
        @Size(max = 255) String middleName,
        @Size(max = 255) String lastName,
        @Size(max = 50) String nameExt
) {
    public void applyTo(People p) {
        p.setFirstName(clean(firstName));
        p.setMiddleName(clean(middleName));
        p.setLastName(clean(lastName));
        p.setNameExt(clean(nameExt));
    }
}