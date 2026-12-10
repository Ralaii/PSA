package com.example.psa.repository;

import com.example.psa.entity.CoeRequestPdf;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public interface CoeRequestPdfRepository extends JpaRepository<CoeRequestPdf, UUID> {
    /** Which of these requests have a saved PDF (one query for a whole page, without loading the bytes). */
    @Query("select p.coeRequestId from CoeRequestPdf p where p.coeRequestId in :ids")
    Set<UUID> findIdsIn(@Param("ids") Collection<UUID> ids);
}
