package com.example.psa.dto.applicantShared;

import com.example.psa.entity.People;
import com.example.psa.entity.PeopleWorkHistory;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

import static com.example.psa.util.Text.clean;

public record WorkHistoryItem(
        @Size(max = 255) String companyName,
        @Size(max = 255) String positionTitle,
        LocalDate startDate,
        LocalDate endDate
) {
    public static WorkHistoryItem from(PeopleWorkHistory w) {
        return new WorkHistoryItem(w.getCompanyName(), w.getPositionTitle(), w.getStartDate(), w.getEndDate());
    }

    public boolean hasRequiredFields() {
        return clean(companyName) != null && clean(positionTitle) != null && startDate != null;
    }

    public PeopleWorkHistory toEntity(People p) {
        PeopleWorkHistory w = new PeopleWorkHistory();
        w.setPeople(p);
        w.setCompanyName(clean(companyName));
        w.setPositionTitle(clean(positionTitle));
        w.setStartDate(startDate);
        w.setEndDate(endDate);
        return w;
    }
}