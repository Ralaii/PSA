package com.example.psa.repository;

import com.example.psa.entity.PasswordReset;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetRepository extends JpaRepository<PasswordReset, UUID> {

    @Query("select r from PasswordReset r join fetch r.user u join fetch u.people where r.tokenHash = :hash")
    Optional<PasswordReset> findByTokenHash(@Param("hash") String hash);

    /** Resetting: locks the row so one link can't be used twice at the same time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from PasswordReset r where r.tokenHash = :hash")
    Optional<PasswordReset> lockByTokenHash(@Param("hash") String hash);

    /** Was a link sent to this account recently? (stops someone flooding an inbox) */
    boolean existsByUserIdAndCreatedAtAfter(UUID userId, Instant after);

    /** A new link, or a reset, makes every older open link for the account useless. */
    @Modifying
    @Query("update PasswordReset r set r.usedAt = :now where r.user.id = :userId and r.usedAt is null")
    int closeOpenForUser(@Param("userId") UUID userId, @Param("now") Instant now);

    @Modifying
    @Query("delete from PasswordReset r where r.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}
