package com.example.psa.repository;

import com.example.psa.entity.EmailVerification;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface EmailVerificationRepository extends JpaRepository<EmailVerification, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from EmailVerification v join fetch v.user u join fetch u.people where v.tokenHash = :hash")
    Optional<EmailVerification> lockByTokenHash(@Param("hash") String hash);

    boolean existsByUserIdAndCreatedAtAfter(UUID userId, Instant after);

    @Modifying
    @Query("update EmailVerification v set v.usedAt = :now where v.user.id = :userId and v.usedAt is null")
    int closeOpenForUser(@Param("userId") UUID userId, @Param("now") Instant now);

    @Modifying
    @Query("delete from EmailVerification v where v.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}
