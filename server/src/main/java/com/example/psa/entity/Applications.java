package com.example.psa.entity;

import com.example.psa.enums.ApplicationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "applications",
        uniqueConstraints = @UniqueConstraint(columnNames = {"job_posting_id", "people_id"})
)
@Getter
@Setter
public class Applications {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_posting_id", nullable = false)
    private JobPosting jobPosting;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "people_id", nullable = false)
    private People people;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ApplicationStatus status  = ApplicationStatus.DRAFT;

    @Column(name = "previously_employed")
    private boolean previouslyEmployed;

    @Column(name = "previous_employment_details", columnDefinition = "text")
    private String previousEmploymentDetails;

    @Column(name = "cover_letter", columnDefinition = "text")
    private String coverLetter;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @JoinColumn(name = "reviewed_by")
    @ManyToOne(fetch = FetchType.LAZY)
    private User reviewedBy;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}
