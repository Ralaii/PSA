package com.example.psa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/** The COE PDF exactly as it was when its request was logged. */
@Entity
@Table(name = "coe_request_pdfs")
@Getter
@Setter
@NoArgsConstructor
public class CoeRequestPdf {
    @Id
    @Column(name = "coe_request_id")
    private UUID coeRequestId;

    @Column(nullable = false)
    private byte[] data;

    public CoeRequestPdf(UUID coeRequestId, byte[] data) {
        this.coeRequestId = coeRequestId;
        this.data = data;
    }
}
