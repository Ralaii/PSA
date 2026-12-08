package com.example.psa.repository;

import com.example.psa.entity.CoeFooterLogo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CoeFooterLogoRepository extends JpaRepository<CoeFooterLogo, UUID> {
    List<CoeFooterLogo> findAllByOrderByIsDefaultDescNameAsc();

    Optional<CoeFooterLogo> findFirstByIsDefaultTrue();

    boolean existsByNameIgnoreCase(String name);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update CoeFooterLogo l set l.isDefault = false where l.isDefault = true")
    void clearDefault();
}
