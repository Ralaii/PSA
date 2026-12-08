package com.example.psa.repository;

import com.example.psa.dto.response.document.FileRow;
import com.example.psa.dto.response.trash.TrashedDocumentRow;
import com.example.psa.entity.Document;
import com.example.psa.enums.DocumentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
    List<Document> findByPeopleIdAndDeletedAtIsNull(UUID peopleId);
    List<Document> findByPeopleIdAndDeletedAtIsNotNull(UUID peopleId);

    // ---- Files page ----

    /**
     * Files not in the Trash. q comes from LikePattern.contains ("" = all). No parameter may be null
     * (PostgreSQL can't type a null bind): pass every type for "any type", and
     * anyExpiry = true to skip the expiry window [expiresFrom, expiresBefore).
     */
    @Query(value = """
        select new com.example.psa.dto.response.document.FileRow(
            d.id, d.fileName, d.type, d.sizeBytes, d.uploadedAt, d.expiresAt,
            p.firstName, p.lastName, e.id, e.employeeNumber)
        from Document d
        join d.people p
        left join Employee e on e.people = p
        where d.deletedAt is null
          and d.type in :types
          and (:anyExpiry = true or (d.expiresAt >= :expiresFrom and d.expiresAt < :expiresBefore))
          and (:q = ''
               or lower(d.fileName) like :q escape '!'
               or lower(concat(p.firstName, ' ', p.lastName)) like :q escape '!'
               or lower(coalesce(e.employeeNumber, '')) like :q escape '!')
        order by d.uploadedAt desc, d.fileName
        """,
        countQuery = """
        select count(d)
        from Document d
        join d.people p
        left join Employee e on e.people = p
        where d.deletedAt is null
          and d.type in :types
          and (:anyExpiry = true or (d.expiresAt >= :expiresFrom and d.expiresAt < :expiresBefore))
          and (:q = ''
               or lower(d.fileName) like :q escape '!'
               or lower(concat(p.firstName, ' ', p.lastName)) like :q escape '!'
               or lower(coalesce(e.employeeNumber, '')) like :q escape '!')
        """)
    Page<FileRow> findFiles(@Param("q") String q,
                            @Param("types") Collection<DocumentType> types,
                            @Param("anyExpiry") boolean anyExpiry,
                            @Param("expiresFrom") LocalDate expiresFrom,
                            @Param("expiresBefore") LocalDate expiresBefore,
                            Pageable pageable);

    // ---- Trash ----

    /** q comes from LikePattern.contains; "" matches everything. */
    @Query(value = """
        select new com.example.psa.dto.response.trash.TrashedDocumentRow(
            d.id, d.fileName, d.type, d.sizeBytes, d.deletedAt,
            p.firstName, p.lastName, du.username)
        from Document d
        join d.people p
        left join d.deletedBy du
        where d.deletedAt is not null
          and (:q = ''
               or lower(d.fileName) like :q escape '!'
               or lower(concat(p.firstName, ' ', p.lastName)) like :q escape '!')
        order by d.deletedAt desc
        """,
        countQuery = """
        select count(d)
        from Document d
        join d.people p
        where d.deletedAt is not null
          and (:q = ''
               or lower(d.fileName) like :q escape '!'
               or lower(concat(p.firstName, ' ', p.lastName)) like :q escape '!')
        """)
    Page<TrashedDocumentRow> findTrash(@Param("q") String q, Pageable pageable);

    List<Document> findByIdInAndDeletedAtIsNotNull(Collection<UUID> ids);

    List<Document> findByDeletedAtIsNotNull();

    /** Trashed before the cutoff: due for permanent deletion. */
    List<Document> findByDeletedAtBefore(Instant cutoff);
}
