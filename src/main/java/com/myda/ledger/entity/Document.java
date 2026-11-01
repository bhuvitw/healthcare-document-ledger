
package com.myda.ledger.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(
            name = "external_reference",
            nullable = false,
            unique = true,
            length = 100
    )
    private String externalReference;

    @Column(
            name = "patient_reference",
            nullable = false,
            length = 100
    )
    private String patientReference;

    @Column(
            name = "file_name",
            nullable = false,
            length = 255
    )
    private String fileName;

    @Column(name = "document_type", length = 50)
    private String documentType;

    @Column(length = 30)
    private String status = "PENDING";

    @Column(name = "received_at")
    private LocalDateTime receivedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // Required by JPA/Hibernate
    protected Document() {
    }

    // Constructor for creating new documents
    public Document(
            String externalReference,
            String patientReference,
            String fileName,
            String documentType
    ) {
        this.externalReference = externalReference;
        this.patientReference = patientReference;
        this.fileName = fileName;
        this.documentType = documentType;
        this.status = "PENDING";
        this.receivedAt = LocalDateTime.now();
        this.createdAt = LocalDateTime.now();
    }

    // Getters

    public UUID getId() {
        return id;
    }

    public String getExternalReference() {
        return externalReference;
    }

    public String getPatientReference() {
        return patientReference;
    }

    public String getFileName() {
        return fileName;
    }

    public String getDocumentType() {
        return documentType;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // Setters

    public void setExternalReference(String externalReference) {
        this.externalReference = externalReference;
    }

    public void setPatientReference(String patientReference) {
        this.patientReference = patientReference;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public void setDocumentType(String documentType) {
        this.documentType = documentType;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setReceivedAt(LocalDateTime receivedAt) {
        this.receivedAt = receivedAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
