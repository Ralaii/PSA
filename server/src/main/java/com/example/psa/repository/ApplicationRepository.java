package com.example.psa.repository;

import com.example.psa.entity.Application;
import com.example.psa.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {
    Optional<Application> findByPeopleIdAndStatus(UUID peopleId, ApplicationStatus status);
    Optional<Application> findFirstByPeopleIdOrderByUpdatedAtDesc(UUID peopleId);
    boolean existsByPeopleIdAndStatus(UUID peopleId, ApplicationStatus status);
    boolean existsByPeopleIdAndStatusNot(UUID peopleId, ApplicationStatus status);
    boolean existsByPeopleIdAndJobPostingIdAndIdNot(UUID peopleId, UUID jobPostingId, UUID id);
}
