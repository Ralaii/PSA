package com.example.psa.repository;

import com.example.psa.entity.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface SessionRepository extends JpaRepository<UserSession, UUID> {

//    REVOKING USER ACCESS
    @Modifying
    @Transactional
    @Query("update UserSession s set s.revokedAt = :now " +
            "where s.user.id = :userId and s.revokedAt is null")
    int revokeAllForUser(@Param("userId") UUID userId, @Param("now") Instant now);

    /** Password changed: sign out everywhere except the device that changed it. */
    @Modifying
    @Transactional
    @Query("update UserSession s set s.revokedAt = :now " +
            "where s.user.id = :userId and s.id <> :keep and s.revokedAt is null")
    int revokeOthersForUser(@Param("userId") UUID userId, @Param("keep") UUID keepSessionId, @Param("now") Instant now);

    boolean existsByIdAndRevokedAtIsNull(UUID sessionId);

    // session + user in one query: runs on every authenticated request
    @Query("select s from UserSession s join fetch s.user where s.id = :id")
    Optional<UserSession> findWithUserById(@Param("id") UUID id);

    // bulk delete: the derived deleteBy... loads every row into memory first
    @Modifying
    @Query("delete from UserSession s where s.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}