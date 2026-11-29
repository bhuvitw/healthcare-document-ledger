# Healthcare Document Ledger

A reliable Java Spring Boot REST API for managing healthcare document metadata, backed by PostgreSQL.

---

## 1. Project Purpose

Healthcare systems receive diagnostic reports, laboratory results, medical scans, and clinical letters from distributed sources. The **Healthcare Document Ledger** serves as an auditable metadata registry:
- Tracks document provenance, patient references, and processing status.
- Prevents duplicate submissions using strict external reference uniqueness.
- Provides deterministic, database-level paginated queries for downstream clinical ingestion.
- Enforces strict input validation and RFC 7807 problem details error handling.

> **Note on Scope:** This service manages document **metadata**. Document binary storage (e.g., S3/blob store) and regulatory HIPAA compliance certifications are not part of this core ledger service.

---

## 2. Technology Stack

- **Language:** Java 21 (LTS)
- **Framework:** Spring Boot 4.1.2
- **Persistence:** Spring Data JPA / Hibernate ORM
- **Database:** PostgreSQL 16
- **Validation:** Jakarta Bean Validation (Hibernate Validator)
- **Build Tool:** Apache Maven (with `./mvnw` wrapper)
- **Testing:** JUnit 5, Mockito, Spring Boot Test (`@WebMvcTest`, `@SpringBootTest`)
- **Error Standard:** RFC 7807 Problem Details (`ProblemDetail`)

---

## 3. Architecture Overview & Request Flow

The application follows standard Layered Architecture with strict separation of concerns:

```
[ HTTP Client ]
      │
      ▼
┌────────────────────────┐
│   DocumentController   │  Handles HTTP requests, path variables, query parameters,
└───────────┬────────────┘  and triggers Jakarta validation (@Valid).
            │
            ▼
┌────────────────────────┐
│    DocumentService     │  Contains business logic, duplicate checks,
└───────────┬────────────┘  pagination boundary clamping, and DTO mapping.
            │
            ▼
┌────────────────────────┐
│   DocumentRepository   │  Spring Data JPA repository interface defining
└───────────┬────────────┘  derived queries and paginated database lookups.
            │
            ▼
┌────────────────────────┐
│   PostgreSQL Database  │  Stores rows in "documents" table with UUID primary key
└────────────────────────┘  and unique index on external_reference.
```

### Centralized Exception Architecture
- `GlobalExceptionHandler` (`@RestControllerAdvice`):
  - Intercepts domain `DuplicateDocumentException` $\rightarrow$ HTTP 409 Conflict.
  - Intercepts Spring Data / JDBC `DataIntegrityViolationException` for PostgreSQL SQLState `23505` (unique constraint violation) $\rightarrow$ HTTP 409 Conflict.
  - Non-duplicate database integrity failures are mapped to HTTP 500 Internal Server Error without leaking internal stack traces.
- `DocumentNotFoundException`: Annotated with `@ResponseStatus(HttpStatus.NOT_FOUND)` $\rightarrow$ HTTP 404 Not Found.
- Jakarta Validation failures: Handled by Spring MVC DispatcherServlet $\rightarrow$ HTTP 400 Bad Request.

---

## 4. Database Setup Requirements

A running PostgreSQL 16 instance is required for live execution.

### Database & User Setup
Connect to PostgreSQL using your administrative tool or CLI:
```sql
CREATE DATABASE healthcare_ledger;
CREATE USER ledger_user WITH ENCRYPTED PASSWORD 'your_secure_password';
GRANT ALL PRIVILEGES ON DATABASE healthcare_ledger TO ledger_user;
```

### Table Schema (`public.documents`)
The table schema can be automatically maintained via JPA (`spring.jpa.hibernate.ddl-auto=update`) or pre-created with:
```sql
CREATE TABLE public.documents (
    id UUID PRIMARY KEY,
    external_reference VARCHAR(100) NOT NULL,
    patient_reference VARCHAR(100) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    document_type VARCHAR(50),
    status VARCHAR(30) DEFAULT 'PENDING',
    received_at TIMESTAMP(6) WITHOUT TIME ZONE,
    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT uq_documents_external_reference UNIQUE (external_reference)
);
```

---

## 5. Environment Configuration

To prevent exposing credentials in version control, the database password is read from the `DB_PASSWORD` environment variable.

### Setting the Environment Variable (Linux/macOS)
```bash
export DB_PASSWORD='your_secure_password'
```

### Configuration Property Binding
In `src/main/resources/application.properties`:
```properties
spring.application.name=healthcare-document-ledger
spring.datasource.url=jdbc:postgresql://localhost:5432/healthcare_ledger
spring.datasource.username=ledger_user
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```

For automated test runs (`./mvnw test`), test configuration is isolated in `src/test/resources/application.properties` with a fallback test password so unit and slice tests remain hermetic without needing local environment variables.

---

## 6. How to Run the Application

1. Verify PostgreSQL is running:
   ```bash
   pg_isready
   ```
2. Export the database password:
   ```bash
   export DB_PASSWORD='your_secure_password'
   ```
3. Start the application:
   ```bash
   ./mvnw spring-boot:run
   ```
   The application starts on port `8080`.

### Optional: Running with Demo Data Seeder
To run the application with sample pre-seeded records, activate the `demo` profile:
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

---

## 7. API Endpoints & Examples

### Health Check
```bash
curl -i -X GET http://localhost:8080/api/v1/health
```
**Response (HTTP 200 OK):**
```text
Ledger is operational
```

---

### Ingest Document Metadata
`POST /api/v1/documents`

**Request:**
```bash
curl -i -X POST http://localhost:8080/api/v1/documents \
  -H "Content-Type: application/json" \
  -d '{
    "externalReference": "EXT-REF-2026-001",
    "patientReference": "PAT-98432",
    "fileName": "blood_panel_results.pdf",
    "documentType": "LAB_REPORT"
  }'
```

**Response (HTTP 201 Created):**
```json
{
  "id": "78a3b992-8a69-4547-861b-dc25248a35a6",
  "externalReference": "EXT-REF-2026-001",
  "patientReference": "PAT-98432",
  "fileName": "blood_panel_results.pdf",
  "documentType": "LAB_REPORT",
  "status": "PENDING",
  "receivedAt": "2026-11-29T10:36:25.025237",
  "createdAt": "2026-11-29T10:36:25.025295"
}
```

---

### Retrieve Document by ID
`GET /api/v1/documents/{id}`

**Request:**
```bash
curl -i -X GET http://localhost:8080/api/v1/documents/78a3b992-8a69-4547-861b-dc25248a35a6
```

**Response (HTTP 200 OK):**
```json
{
  "id": "78a3b992-8a69-4547-861b-dc25248a35a6",
  "externalReference": "EXT-REF-2026-001",
  "patientReference": "PAT-98432",
  "fileName": "blood_panel_results.pdf",
  "documentType": "LAB_REPORT",
  "status": "PENDING",
  "receivedAt": "2026-11-29T10:36:25.025237",
  "createdAt": "2026-11-29T10:36:25.025295"
}
```

**Missing Resource (HTTP 404 Not Found):**
```json
{
  "timestamp": "2026-11-29T05:06:36.096Z",
  "status": 404,
  "error": "Not Found",
  "path": "/api/v1/documents/00000000-0000-0000-0000-000000000000"
}
```

**Malformed UUID (HTTP 400 Bad Request):**
```json
{
  "timestamp": "2026-11-29T05:06:36.154Z",
  "status": 400,
  "error": "Bad Request",
  "path": "/api/v1/documents/not-a-uuid"
}
```

---

### List Documents with Pagination
`GET /api/v1/documents?page=0&size=10`

**Request:**
```bash
curl -i -X GET "http://localhost:8080/api/v1/documents?page=0&size=10"
```

**Response (HTTP 200 OK):**
```json
{
  "content": [
    {
      "id": "78a3b992-8a69-4547-861b-dc25248a35a6",
      "externalReference": "EXT-REF-2026-001",
      "patientReference": "PAT-98432",
      "fileName": "blood_panel_results.pdf",
      "documentType": "LAB_REPORT",
      "status": "PENDING",
      "receivedAt": "2026-11-29T10:36:25.025237",
      "createdAt": "2026-11-29T10:36:25.025295"
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 10,
    "sort": { "sorted": true, "unsorted": false, "empty": false },
    "offset": 0,
    "paged": true,
    "unpaged": false
  },
  "totalElements": 1,
  "totalPages": 1,
  "last": true,
  "numberOfElements": 1,
  "first": true,
  "size": 10,
  "number": 0,
  "sort": { "sorted": true, "unsorted": false, "empty": false },
  "empty": false
}
```

---

## 8. Pagination Parameters & Behavior

- **Parameters:**
  - `page`: 0-indexed page index (default: `0`).
  - `size`: Number of records per page (default: `10`).
- **Safety Clamping:**
  - `page < 0` is normalized to `0`.
  - `size` is clamped to the range $[1, 50]$. A request specifying `?size=100` is safely clamped to `50`.
- **Deterministic Ordering:**
  - Results are sorted by `createdAt DESC, id DESC`.
  - This compound sort ensures deterministic pagination traversal even when multiple records share identical timestamps.

---

## 9. Validation & Error Handling

### Request Validation Rules (`DocumentRequest`)
- `externalReference`: `@NotBlank` (cannot be null, empty, or whitespace)
- `patientReference`: `@NotBlank`
- `fileName`: `@NotBlank`
- `documentType`: `@NotBlank`

### Conflict Handling (`DuplicateDocumentException` / RFC 7807)
Attempting to register a duplicate `externalReference` returns HTTP 409 Conflict:
```http
HTTP/1.1 409 Conflict
Content-Type: application/problem+json

{
  "type": "about:blank",
  "title": "Document Conflict",
  "status": 409,
  "detail": "Document already exists: EXT-REF-2026-001",
  "instance": "/api/v1/documents"
}
```

---

## 10. Automated Testing

The automated test suite runs via Maven Surefire:
```bash
./mvnw test
```

### Test Suite Structure (22 Passing Tests)
1. **`HealthcareDocumentLedgerApplicationTests` (1 test):**
   - Verifies the Spring ApplicationContext bootstraps cleanly.
2. **`DocumentServiceTest` (9 unit tests):**
   - Pure Mockito unit tests validating business logic without database overhead.
   - Tests document creation, UUID propagation, duplicate detection, single record retrieval, 404 exception throwing, default pagination, explicit paging, empty result sets, and page size clamping.
3. **`DocumentControllerTest` (12 slice tests):**
   - `@WebMvcTest` slice tests verifying HTTP contracts, JSON serialization, HTTP 201 Created, HTTP 200 OK, HTTP 400 validation failures, HTTP 400 malformed UUIDs, HTTP 404 missing resource handling, and HTTP 409 RFC 7807 problem details responses.

---

## 11. Current Limitations & Roadmap

1. **Database Schema Versioning:**
   - Schema generation currently relies on Hibernate's `ddl-auto=update`.
   - *Future work:* Introduce Flyway or Liquibase for version-controlled, production-safe migrations.
2. **Query Filtering:**
   - Document listing supports pagination but lacks multi-parameter filtering (e.g. filtering by `patientReference`, `status`, or date range).
   - *Future work:* Implement Spring Data JPA `Specification` or QueryDSL.
3. **Audit Trail & Soft Deletes:**
   - The ledger currently provides `createdAt` and `receivedAt` timestamps.
   - *Future work:* Integrate Spring Security and JPA auditing (`@CreatedBy`, `@LastModifiedDate`, `@Version` optimistic locking) along with soft-delete flags.
4. **File Storage:**
   - The ledger stores document *metadata*. File content storage (e.g., S3, Google Cloud Storage, or MinIO) is planned as an auxiliary service.
