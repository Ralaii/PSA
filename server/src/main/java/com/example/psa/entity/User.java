package com.example.psa.entity;

import com.example.psa.enums.AccountStatus;
import com.example.psa.enums.Role;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "people_id", nullable = false, unique = true)
    private People people;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountStatus status = AccountStatus.PENDING;

    /** The address the person proved they own (by opening an emailed link). */
    @Column(name = "verified_email")
    private String verifiedEmail;

    @Column(name = "email_verified_at")
    private java.time.Instant emailVerifiedAt;

    /** Verified while the person's current email is the one that was confirmed. */
    public boolean isEmailVerified() {
        String current = people == null ? null : people.getEmail();
        return current != null && verifiedEmail != null && current.trim().equalsIgnoreCase(verifiedEmail.trim());
    }

    public void markEmailVerified(String email, java.time.Instant at) {
        this.verifiedEmail = email;
        this.emailVerifiedAt = at;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();

    }
}