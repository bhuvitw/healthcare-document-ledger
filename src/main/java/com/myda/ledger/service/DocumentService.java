package com.myda.ledger.service;

import com.myda.ledger.dto.DocumentRequest;
import com.myda.ledger.dto.DocumentResponse;
import com.myda.ledger.entity.Document;
import com.myda.ledger.exception.DocumentNotFoundException;
import com.myda.ledger.exception.DuplicateDocumentException;
import com.myda.ledger.repository.DocumentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;

    public DocumentService(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    public DocumentResponse createDocument(DocumentRequest request) {

        if (documentRepository
                .findByExternalReference(request.getExternalReference())
                .isPresent()) {

            throw new DuplicateDocumentException(
                    "Document already exists: " + request.getExternalReference()
            );
        }

        Document document = new Document(
                request.getExternalReference(),
                request.getPatientReference(),
                request.getFileName(),
                request.getDocumentType()
        );

        Document savedDocument = documentRepository.save(document);

        return mapToResponse(savedDocument);
    }

    public DocumentResponse getDocumentById(UUID id) {
        return documentRepository.findById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found with ID: " + id));
    }

    public Page<DocumentResponse> getDocuments(int page, int size) {
        int validPage = Math.max(page, 0);
        int validSize = (size <= 0) ? 10 : Math.min(size, 50);

        Pageable pageable = PageRequest.of(
                validPage,
                validSize,
                Sort.by(Sort.Direction.DESC, "createdAt")
                        .and(Sort.by(Sort.Direction.DESC, "id"))
        );

        return documentRepository.findAll(pageable)
                .map(this::mapToResponse);
    }

    public String getStatus() {
        return "Ledger is operational";
    }

    private DocumentResponse mapToResponse(Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getExternalReference(),
                document.getPatientReference(),
                document.getFileName(),
                document.getDocumentType(),
                document.getStatus(),
                document.getReceivedAt(),
                document.getCreatedAt()
        );
    }
}
