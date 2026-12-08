package com.example.psa.entity;

import com.example.psa.enums.DocumentType;
import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    private Application application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "people_id", nullable = false)
    private People people;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, name = "type")
    private DocumentType type;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "storage_path")
    private String storagePath;

    @Column(name = "size_bytes")
    private Long sizeBytes;

    @Column(name = "expires_at")
    private LocalDate expiresAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deleted_by")
    private User deletedBy;

    @Column(name = "content_type")
    private String contentType;

    @Column(name = "uploaded_at", updatable = false)
    private LocalDate uploadedAt;

    @PrePersist
    protected void onCreate() {
        this.uploadedAt = LocalDate.now();
    }
}
