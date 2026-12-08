package com.example.psa.dto.response.jobposting;

import com.example.psa.entity.JobPosting;
import com.example.psa.entity.People;
import com.example.psa.entity.User;
import com.example.psa.enums.JobPostingStatus;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record JobPostingSummary(
        UUID id, String title, String position, String branch, int slots,
        JobPostingStatus status, String postedBy, UUID postedById,
        Instant postedAt, LocalDate closesAt
) implements Serializable {
    public static JobPostingSummary from(JobPosting p) {
        User u = p.getPostedBy();
        return new JobPostingSummary(
                p.getId(), p.getTitle(),
                p.getPosition().getName(), p.getBranch().getName(),
                p.getSlots(), p.getStatus(),
                displayName(u),
                u == null ? null : u.getId(),
                p.getPostedAt(), p.getClosesAt());
    }

    private static String displayName(User u) {
        if (u == null) return null;
        People person = u.getPeople();
        if (person != null && person.getFirstName() != null && person.getLastName() != null) {
            return person.getFirstName() + " " + person.getLastName();
        }
        return u.getUsername();
    }
}