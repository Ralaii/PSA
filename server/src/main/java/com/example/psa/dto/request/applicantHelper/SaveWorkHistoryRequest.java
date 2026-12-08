package com.example.psa.dto.request.applicantHelper;

import com.example.psa.dto.applicantShared.WorkHistoryItem;
import com.example.psa.entity.People;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SaveWorkHistoryRequest(
        @NotNull @Size(max = 20)
        List<@Valid WorkHistoryItem> items
) {
        public void applyTo(People p) {
                p.getWorkHistories().clear();      // change the list in place, or orphanRemoval breaks
                for (WorkHistoryItem i : items) {
                        if (i.hasRequiredFields()) p.getWorkHistories().add(i.toEntity(p));
                }
        }
}