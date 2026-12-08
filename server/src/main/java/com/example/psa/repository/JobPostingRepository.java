package com.example.psa.repository;

import com.example.psa.dto.response.jobposting.ApplicantResponse;
import com.example.psa.dto.response.jobposting.JobPostingStatusCount;
import com.example.psa.entity.JobPosting;
import com.example.psa.enums.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobPostingRepository
        extends JpaRepository<JobPosting, UUID>, JpaSpecificationExecutor<JobPosting> {

    @Override
    @EntityGraph(attributePaths = {"position", "branch", "postedBy", "postedBy.people"})
    Page<JobPosting> findAll(Specification<JobPosting> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"position", "branch", "postedBy"})
    Optional<JobPosting> findWithDetailsById(UUID id);

    @Query("""
    select new com.example.psa.dto.response.jobposting.JobPostingStatusCount(a.status, count(a))
    from Application a
    where a.jobPosting.id = :postingId
      and a.status <> com.example.psa.enums.ApplicationStatus.DRAFT
    group by a.status
    """)
    List<JobPostingStatusCount> countByStatus(@Param("postingId") UUID postingId);

    @Query(value = """
    select new com.example.psa.dto.response.jobposting.ApplicantResponse(
        a.id, p.id, concat(p.firstName, ' ', p.lastName), p.email,
        a.status, a.previouslyEmployed, a.submittedAt, r.username, a.updatedAt)
    from Application a
    join a.people p
    left join a.reviewedBy r
    where a.jobPosting.id = :postingId
      and a.status <> com.example.psa.enums.ApplicationStatus.DRAFT
      and (:status is null or a.status = :status)
    order by a.submittedAt desc
    """,
            countQuery = """
    select count(a) from Application a
    where a.jobPosting.id = :postingId
      and a.status <> com.example.psa.enums.ApplicationStatus.DRAFT
      and (:status is null or a.status = :status)
    """)
    Page<ApplicantResponse> findApplicants(@Param("postingId") UUID postingId,
                                           @Param("status") ApplicationStatus status,
                                           Pageable pageable);
    @Query("""
    select p from JobPosting p join fetch p.branch
    where p.status = com.example.psa.enums.JobPostingStatus.POSTED
      and (p.startsAt is null or p.startsAt <= :today)
      and (p.closesAt is null or p.closesAt >= :today)
    order by p.title
""")
    List<JobPosting> findOpen(@Param("today") LocalDate today);
}
