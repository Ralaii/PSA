package com.example.psa.repository;

import com.example.psa.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
    List<Document> findByPeopleIdAndDeletedAtIsNull(UUID peopleId);
    List<Document> findByPeopleIdAndDeletedAtIsNotNull(UUID peopleId);
}
