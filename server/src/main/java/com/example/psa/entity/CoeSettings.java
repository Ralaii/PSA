package com.example.psa.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

/** The single row (id = 1) holding who signs the COE. */
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "coe_settings")
@Getter
@Setter
public class CoeSettings {
    public static final short ID = 1;

    @Id
    private Short id;

    @Column(name = "signatory_name")
    private String signatoryName;

    @Column(name = "signatory_position")
    private String signatoryPosition;

    @Column(name = "signatory_designation")
    private String signatoryDesignation;

    @Column(name = "office_name", nullable = false)
    private String officeName;

    @Column(name = "issue_place", nullable = false)
    private String issuePlace;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    @LastModifiedBy
    @Column(name = "updated_by")
    private String updatedBy;

    /**
     * The values the V10 migration seeds, for when the row is missing (e.g. data wiped or
     * restored without it). Not saved until someone saves the settings; the name stays empty.
     */
    public static CoeSettings defaults() {
        CoeSettings s = new CoeSettings();
        s.setId(ID);
        s.setSignatoryDesignation("Officer-in-Charge");
        s.setOfficeName("NCR Provincial Statistical Office III");
        s.setIssuePlace("Makati City");
        return s;
    }
}
