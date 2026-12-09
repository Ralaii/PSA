package com.example.psa.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** One save of a contract's remarks and Unsatisfactory tag: what it was set to, by whom, when. */
@Entity
@Table(name = "contract_evaluation_history")
@Getter
@Setter
public class ContractEvaluationHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contract_id", nullable = false, updatable = false)
    private EmploymentContract contract;

    @Column(columnDefinition = "text", updatable = false)
    private String remarks;

    @Column(nullable = false, updatable = false)
    private boolean unsatisfactory;

    @Column(name = "unsatisfactory_reason", columnDefinition = "text", updatable = false)
    private String unsatisfactoryReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "changed_by", updatable = false)
    private User changedBy;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    @PrePersist
    void onCreate() {
        if (changedAt == null) changedAt = Instant.now();
    }
}
