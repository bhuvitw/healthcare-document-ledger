package com.myda.ledger.service;

import com.myda.ledger.dto.DocumentRequest;
import com.myda.ledger.dto.DocumentResponse;
import com.myda.ledger.entity.Document;
import com.myda.ledger.exception.DocumentNotFoundException;
import com.myda.ledger.exception.DuplicateDocumentException;
import com.myda.ledger.repository.DocumentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock
    private DocumentRepository documentRepository;

    @InjectMocks
    private DocumentService documentService;

    @Test
    @DisplayName("createDocument successfully saves and returns response with generated UUID when reference is unique")
    void createDocument_success() {
        // Arrange
        DocumentRequest request = new DocumentRequest();
        request.setExternalReference("EXT-DOC-001");
        request.setPatientReference("PAT-100");
        request.setFileName("chest-xray.pdf");
        request.setDocumentType("RADIOLOGY");

        UUID generatedId = UUID.randomUUID();

        when(documentRepository.findByExternalReference("EXT-DOC-001"))
                .thenReturn(Optional.empty());

        // Simulate JPA provider assigning a generated UUID upon save
        when(documentRepository.save(any(Document.class)))
                .thenAnswer(invocation -> {
                    Document doc = invocation.getArgument(0);
                    ReflectionTestUtils.setField(doc, "id", generatedId);
                    return doc;
                });

        // Act
        DocumentResponse response = documentService.createDocument(request);

        // Assert
        assertNotNull(response);
        assertNotNull(response.getId(), "Persisted document response must contain a non-null ID");
        assertEquals(generatedId, response.getId(), "Returned ID must match the entity UUID assigned by persistence");
        assertEquals("EXT-DOC-001", response.getExternalReference());
        assertEquals("PAT-100", response.getPatientReference());
        assertEquals("chest-xray.pdf", response.getFileName());
        assertEquals("RADIOLOGY", response.getDocumentType());
        assertEquals("PENDING", response.getStatus());
        assertNotNull(response.getReceivedAt());
        assertNotNull(response.getCreatedAt());

        verify(documentRepository, times(1)).findByExternalReference("EXT-DOC-001");
        verify(documentRepository, times(1)).save(any(Document.class));
    }

    @Test
    @DisplayName("createDocument throws DuplicateDocumentException and never saves when reference already exists")
    void createDocument_duplicateReference_throwsDuplicateDocumentException() {
        // Arrange
        DocumentRequest request = new DocumentRequest();
        request.setExternalReference("EXT-DOC-DUPLICATE");
        request.setPatientReference("PAT-100");
        request.setFileName("blood-test.pdf");
        request.setDocumentType("LAB_REPORT");

        Document existing = new Document(
                "EXT-DOC-DUPLICATE",
                "PAT-999",
                "old-blood-test.pdf",
                "LAB_REPORT"
        );

        when(documentRepository.findByExternalReference("EXT-DOC-DUPLICATE"))
                .thenReturn(Optional.of(existing));

        // Act & Assert
        DuplicateDocumentException exception = assertThrows(
                DuplicateDocumentException.class,
                () -> documentService.createDocument(request)
        );

        assertTrue(exception.getMessage().contains("EXT-DOC-DUPLICATE"));
        verify(documentRepository, times(1)).findByExternalReference("EXT-DOC-DUPLICATE");
        verify(documentRepository, never()).save(any(Document.class));
    }

    @Test
    @DisplayName("getDocumentById returns mapped DocumentResponse when document exists")
    void getDocumentById_found_returnsDocumentResponse() {
        // Arrange
        UUID docId = UUID.randomUUID();
        Document document = new Document(
                "EXT-DOC-FIND",
                "PAT-200",
                "brain-mri.pdf",
                "RADIOLOGY"
        );
        ReflectionTestUtils.setField(document, "id", docId);

        when(documentRepository.findById(docId)).thenReturn(Optional.of(document));

        // Act
        DocumentResponse response = documentService.getDocumentById(docId);

        // Assert
        assertNotNull(response);
        assertEquals(docId, response.getId());
        assertEquals("EXT-DOC-FIND", response.getExternalReference());
        assertEquals("PAT-200", response.getPatientReference());
        assertEquals("brain-mri.pdf", response.getFileName());
        assertEquals("RADIOLOGY", response.getDocumentType());
        assertEquals("PENDING", response.getStatus());
        assertNotNull(response.getReceivedAt());
        assertNotNull(response.getCreatedAt());

        verify(documentRepository, times(1)).findById(docId);
    }

    @Test
    @DisplayName("getDocumentById throws DocumentNotFoundException when document does not exist")
    void getDocumentById_notFound_throwsDocumentNotFoundException() {
        // Arrange
        UUID missingId = UUID.randomUUID();
        when(documentRepository.findById(missingId)).thenReturn(Optional.empty());

        // Act & Assert
        DocumentNotFoundException exception = assertThrows(
                DocumentNotFoundException.class,
                () -> documentService.getDocumentById(missingId)
        );

        assertTrue(exception.getMessage().contains(missingId.toString()));
        verify(documentRepository, times(1)).findById(missingId);
    }

    @Test
    @DisplayName("getDocuments with default pagination queries repository with page=0, size=10 and descending sort")
    void getDocuments_defaultPagination_queriesRepositoryWithExpectedPageableAndSort() {
        UUID docId = UUID.randomUUID();
        Document doc = new Document("EXT-001", "PAT-100", "scan.pdf", "REPORT");
        ReflectionTestUtils.setField(doc, "id", docId);
        Page<Document> page = new PageImpl<>(List.of(doc), PageRequest.of(0, 10), 1);

        when(documentRepository.findAll(any(Pageable.class))).thenReturn(page);

        Page<DocumentResponse> result = documentService.getDocuments(0, 10);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertEquals("EXT-001", result.getContent().get(0).getExternalReference());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(documentRepository).findAll(captor.capture());
        Pageable captured = captor.getValue();
        assertEquals(0, captured.getPageNumber());
        assertEquals(10, captured.getPageSize());
        assertNotNull(captured.getSort().getOrderFor("createdAt"));
        assertEquals(Sort.Direction.DESC, captured.getSort().getOrderFor("createdAt").getDirection());
    }

    @Test
    @DisplayName("getDocuments with explicit page and size passes parameters to repository")
    void getDocuments_explicitPageAndSize_usesSpecifiedParameters() {
        when(documentRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        documentService.getDocuments(2, 25);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(documentRepository).findAll(captor.capture());
        Pageable captured = captor.getValue();
        assertEquals(2, captured.getPageNumber());
        assertEquals(25, captured.getPageSize());
    }

    @Test
    @DisplayName("getDocuments with size exceeding 50 clamps page size to 50")
    void getDocuments_sizeExceedsLimit_clampsPageSizeTo50() {
        when(documentRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        documentService.getDocuments(0, 100);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(documentRepository).findAll(captor.capture());
        Pageable captured = captor.getValue();
        assertEquals(50, captured.getPageSize());
    }

    @Test
    @DisplayName("getDocuments with empty results returns empty page with correct metadata")
    void getDocuments_emptyResults_returnsEmptyPageWithCorrectMetadata() {
        when(documentRepository.findAll(any(Pageable.class)))
                .thenReturn(Page.empty(PageRequest.of(0, 10)));

        Page<DocumentResponse> result = documentService.getDocuments(0, 10);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        assertEquals(0, result.getTotalElements());
        assertEquals(0, result.getTotalPages());
        assertTrue(result.getContent().isEmpty());
    }

    @Test
    @DisplayName("getStatus returns operational status message")
    void getStatus_returnsOperationalMessage() {
        String status = documentService.getStatus();
        assertEquals("Ledger is operational", status);
    }
}
