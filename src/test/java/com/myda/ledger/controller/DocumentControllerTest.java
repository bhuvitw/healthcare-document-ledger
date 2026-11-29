package com.myda.ledger.controller;

import com.myda.ledger.dto.DocumentRequest;
import com.myda.ledger.dto.DocumentResponse;
import com.myda.ledger.exception.DocumentNotFoundException;
import com.myda.ledger.exception.DuplicateDocumentException;
import com.myda.ledger.service.DocumentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DocumentController.class)
class DocumentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DocumentService documentService;

    @Test
    @DisplayName("POST /api/v1/documents with valid payload returns 201 Created and response body")
    void createDocument_validPayload_returnsCreated() throws Exception {
        UUID docId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        DocumentResponse response = new DocumentResponse(
                docId,
                "DOC-VALID-001",
                "PAT-100",
                "ultrasound.pdf",
                "ULTRASOUND",
                "PENDING",
                now,
                now
        );

        when(documentService.createDocument(any(DocumentRequest.class)))
                .thenReturn(response);

        String jsonPayload = """
                {
                    "externalReference": "DOC-VALID-001",
                    "patientReference": "PAT-100",
                    "fileName": "ultrasound.pdf",
                    "documentType": "ULTRASOUND"
                }
                """;

        mockMvc.perform(post("/api/v1/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(docId.toString()))
                .andExpect(jsonPath("$.externalReference").value("DOC-VALID-001"))
                .andExpect(jsonPath("$.patientReference").value("PAT-100"))
                .andExpect(jsonPath("$.fileName").value("ultrasound.pdf"))
                .andExpect(jsonPath("$.documentType").value("ULTRASOUND"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        verify(documentService, times(1)).createDocument(any(DocumentRequest.class));
    }

    @Test
    @DisplayName("POST /api/v1/documents with blank fields returns 400 Bad Request and halts processing")
    void createDocument_blankFields_returnsBadRequest() throws Exception {
        String invalidPayload = """
                {
                    "externalReference": "",
                    "patientReference": "   ",
                    "fileName": "",
                    "documentType": ""
                }
                """;

        mockMvc.perform(post("/api/v1/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest());

        verify(documentService, never()).createDocument(any(DocumentRequest.class));
    }

    @Test
    @DisplayName("POST /api/v1/documents returns 409 Conflict when external reference already exists")
    void createDocument_duplicateReference_returns409Conflict() throws Exception {
        when(documentService.createDocument(any(DocumentRequest.class)))
                .thenThrow(new DuplicateDocumentException("Document already exists: DOC-DUPLICATE"));

        String payload = """
                {
                    "externalReference": "DOC-DUPLICATE",
                    "patientReference": "PAT-100",
                    "fileName": "report.pdf",
                    "documentType": "GENERAL"
                }
                """;

        mockMvc.perform(post("/api/v1/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Document Conflict"))
                .andExpect(jsonPath("$.detail").value("Document already exists: DOC-DUPLICATE"));

        verify(documentService, times(1)).createDocument(any(DocumentRequest.class));
    }

    @Test
    @DisplayName("POST /api/v1/documents returns 409 Conflict on database unique constraint violation")
    void createDocument_uniqueConstraintViolation_returns409Conflict() throws Exception {
        when(documentService.createDocument(any(DocumentRequest.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "could not execute statement",
                        new SQLException("duplicate key value violates unique constraint \"uk_external_reference\"", "23505")
                ));

        String payload = """
                {
                    "externalReference": "DOC-CONCURRENT",
                    "patientReference": "PAT-100",
                    "fileName": "report.pdf",
                    "documentType": "GENERAL"
                }
                """;

        mockMvc.perform(post("/api/v1/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Document Conflict"))
                .andExpect(jsonPath("$.detail").value("A document with this external reference already exists."));

        verify(documentService, times(1)).createDocument(any(DocumentRequest.class));
    }

    @Test
    @DisplayName("POST /api/v1/documents returns 500 Internal Server Error on unrelated database integrity error")
    void createDocument_unrelatedDatabaseError_returns500InternalServerError() throws Exception {
        when(documentService.createDocument(any(DocumentRequest.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "foreign key violation",
                        new SQLException("insert or update violates foreign key constraint", "23503")
                ));

        String payload = """
                {
                    "externalReference": "DOC-FK-FAIL",
                    "patientReference": "PAT-100",
                    "fileName": "report.pdf",
                    "documentType": "GENERAL"
                }
                """;

        mockMvc.perform(post("/api/v1/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.title").value("Database Error"))
                .andExpect(jsonPath("$.detail").value("An unexpected database integrity error occurred."));

        verify(documentService, times(1)).createDocument(any(DocumentRequest.class));
    }

    @Test
    @DisplayName("GET /api/v1/documents/{id} returns 200 OK and DocumentResponse when document exists")
    void getDocumentById_found_returns200AndJson() throws Exception {
        UUID docId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        DocumentResponse response = new DocumentResponse(
                docId,
                "DOC-FIND-001",
                "PAT-200",
                "mri_scan.pdf",
                "RADIOLOGY",
                "PENDING",
                now,
                now
        );

        when(documentService.getDocumentById(docId)).thenReturn(response);

        mockMvc.perform(get("/api/v1/documents/{id}", docId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(docId.toString()))
                .andExpect(jsonPath("$.externalReference").value("DOC-FIND-001"))
                .andExpect(jsonPath("$.patientReference").value("PAT-200"))
                .andExpect(jsonPath("$.fileName").value("mri_scan.pdf"))
                .andExpect(jsonPath("$.documentType").value("RADIOLOGY"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        verify(documentService, times(1)).getDocumentById(docId);
    }

    @Test
    @DisplayName("GET /api/v1/documents/{id} returns 404 Not Found when document does not exist")
    void getDocumentById_notFound_returns404() throws Exception {
        UUID missingId = UUID.randomUUID();

        when(documentService.getDocumentById(missingId))
                .thenThrow(new DocumentNotFoundException("Document not found with ID: " + missingId));

        mockMvc.perform(get("/api/v1/documents/{id}", missingId))
                .andExpect(status().isNotFound());

        verify(documentService, times(1)).getDocumentById(missingId);
    }

    @Test
    @DisplayName("GET /api/v1/documents/{id} with malformed UUID returns 400 Bad Request")
    void getDocumentById_malformedUuid_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/documents/not-a-uuid"))
                .andExpect(status().isBadRequest());

        verify(documentService, never()).getDocumentById(any());
    }

    @Test
    @DisplayName("GET /api/v1/documents with default pagination returns 200 and page metadata")
    void getDocuments_defaultPagination_returns200AndPageContent() throws Exception {
        UUID docId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        DocumentResponse doc = new DocumentResponse(
                docId, "DOC-PAGE-001", "PAT-100", "test.pdf", "REPORT", "PENDING", now, now
        );
        Page<DocumentResponse> page = new PageImpl<>(List.of(doc), PageRequest.of(0, 10), 1);

        when(documentService.getDocuments(0, 10)).thenReturn(page);

        mockMvc.perform(get("/api/v1/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(docId.toString()))
                .andExpect(jsonPath("$.content[0].externalReference").value("DOC-PAGE-001"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        verify(documentService, times(1)).getDocuments(0, 10);
    }

    @Test
    @DisplayName("GET /api/v1/documents with explicit page and size passes parameters to service")
    void getDocuments_explicitPageAndSize_returns200AndPassesParams() throws Exception {
        when(documentService.getDocuments(2, 25)).thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/documents")
                        .param("page", "2")
                        .param("size", "25"))
                .andExpect(status().isOk());

        verify(documentService, times(1)).getDocuments(2, 25);
    }

    @Test
    @DisplayName("GET /api/v1/documents with size exceeding limit clamps to 50")
    void getDocuments_sizeExceedsLimit_clampsTo50() throws Exception {
        when(documentService.getDocuments(0, 50)).thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/documents")
                        .param("size", "100"))
                .andExpect(status().isOk());

        verify(documentService, times(1)).getDocuments(0, 50);
    }

    @Test
    @DisplayName("GET /api/v1/documents with empty results returns 200 and empty content array")
    void getDocuments_emptyResults_returns200AndEmptyContent() throws Exception {
        when(documentService.getDocuments(0, 10)).thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.empty").value(true));

        verify(documentService, times(1)).getDocuments(0, 10);
    }
}
