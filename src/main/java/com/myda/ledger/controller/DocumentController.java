package com.myda.ledger.controller;

import com.myda.ledger.dto.DocumentRequest;
import com.myda.ledger.dto.DocumentResponse;
import com.myda.ledger.service.DocumentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse createDocument(
            @Valid @RequestBody DocumentRequest request) {

        return documentService.createDocument(request);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public DocumentResponse getDocumentById(@PathVariable UUID id) {
        return documentService.getDocumentById(id);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<DocumentResponse> getDocuments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        int cappedSize = Math.min(Math.max(size, 1), 50);
        int validPage = Math.max(page, 0);

        return documentService.getDocuments(validPage, cappedSize);
    }
}
