package com.myda.ledger.repository;

import com.myda.ledger.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DocumentRepository
        extends JpaRepository<Document, UUID> {

    Optional<Document> findByExternalReference(
            String externalReference
    );
}