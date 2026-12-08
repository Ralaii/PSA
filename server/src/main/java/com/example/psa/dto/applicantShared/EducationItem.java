package com.example.psa.dto.applicantShared;

import com.example.psa.entity.People;
import com.example.psa.entity.PeopleEducation;
import com.example.psa.enums.EducationLevel;
import jakarta.validation.constraints.Size;

import static com.example.psa.util.Text.clean;

public record EducationItem(
        EducationLevel educationLevel,
        @Size(max = 255) String schoolName,
        @Size(max = 255) String course,
        Integer yearFrom,
        Integer yearTo
) {
    public static EducationItem from(PeopleEducation e) {
        return new EducationItem(e.getEducationLevel(), e.getSchoolName(), e.getCourse(),
                e.getYearFrom(), e.getYearTo());
    }

    public boolean hasRequiredFields() {
        return educationLevel != null && clean(schoolName) != null && yearFrom != null;
    }

    public PeopleEducation toEntity(People p) {
        PeopleEducation e = new PeopleEducation();
        e.setPeople(p);
        e.setEducationLevel(educationLevel);
        e.setSchoolName(clean(schoolName));
        e.setCourse(clean(course));
        e.setYearFrom(yearFrom);
        e.setYearTo(yearTo);
        return e;
    }
}