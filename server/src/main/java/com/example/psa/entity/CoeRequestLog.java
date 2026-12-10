package com.example.psa.entity;

import com.example.psa.enums.CoeRequestChannel;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** One COE someone asked for (walk-in or email), logged by staff. Soft-deleted: see deletedAt. */
@Entity
@Table(name = "coe_requests")
@Getter
@Setter
public class CoeRequestLog {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CoeRequestChannel channel;

    @Column(length = 200)
    private String purpose;

    @Column(name = "requested_on", nullable = false)
    private LocalDate requestedOn;

    @Column(name = "reference_number", nullable = false, length = 50)
    private String referenceNumber;

    @Column(name = "coe_number", nullable = false, length = 50)
    private String coeNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "logged_by")
    private User loggedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Set when the entry is deleted; it stays (with its PDF) and can be restored. */
    @Column(name = "deleted_at")
    private Instant deletedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deleted_by")
    private User deletedBy;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
