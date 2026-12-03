package com.example.psa.repository.projection;

import com.example.psa.entity.JobPosting;
import com.example.psa.enums.JobPostingStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class JobPostingSpecs {

    private JobPostingSpecs() {}

    public static Specification<JobPosting> filter(boolean mine, String q, UUID userId) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (mine) ps.add(cb.equal(root.get("postedBy").get("id"), userId));
            if (q != null && !q.isBlank()) {
                ps.add(cb.like(cb.lower(root.get("title")), "%" + q.trim().toLowerCase() + "%"));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }

    public static Specification<JobPosting> hasStatus(JobPostingStatus s) {
        return (root, query, cb) -> cb.equal(root.get("status"), s);
    }
}