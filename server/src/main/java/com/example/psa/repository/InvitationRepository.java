package com.example.psa.repository;

import com.example.psa.entity.Invitation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvitationRepository extends JpaRepository<Invitation, UUID> {

    Optional<Invitation> findByTokenHash(String tokenHash);

    /** Accepting: locks the row so one link can't create two accounts. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invitation i where i.tokenHash = :hash")
    Optional<Invitation> lockByTokenHash(@Param("hash") String hash);

    @Query("""
        select i from Invitation i
        where i.acceptedAt is null and i.revokedAt is null and i.expiresAt > :now
        order by i.createdAt desc
    """)
    List<Invitation> findOpen(@Param("now") Instant now);

    @Query("""
        select count(i) > 0 from Invitation i
        where lower(i.email) = lower(:email)
          and i.acceptedAt is null and i.revokedAt is null and i.expiresAt > :now
    """)
    boolean existsOpenForEmail(@Param("email") String email, @Param("now") Instant now);
}
