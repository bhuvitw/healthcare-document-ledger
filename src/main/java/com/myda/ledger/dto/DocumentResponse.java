package com.myda.ledger.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public class DocumentResponse {

    private UUID id;
    private String externalReference;
    private String patientReference;
    private String fileName;
    private String documentType;
    private String status;
    private LocalDateTime receivedAt;
    private LocalDateTime createdAt;

    public DocumentResponse() {
    }

    public DocumentResponse(UUID id, String externalReference, String patientReference, String fileName,
                            String documentType, String status, LocalDateTime receivedAt, LocalDateTime createdAt) {
        this.id = id;
        this.externalReference = externalReference;
        this.patientReference = patientReference;
        this.fileName = fileName;
        this.documentType = documentType;
        this.status = status;
        this.receivedAt = receivedAt;
        this.createdAt = createdAt;
    }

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
}