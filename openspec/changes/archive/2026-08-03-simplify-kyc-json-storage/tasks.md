## 1. Remove Database Infrastructure

- [x] 1.1 Remove `spring-boot-starter-data-jpa` and H2 from `pom.xml`, then verify Hibernate, Spring Data JPA, Jakarta Persistence, and H2 are absent from the runtime dependency tree.
- [x] 1.2 Remove datasource, JPA/Hibernate, schema-generation, and H2 console properties; add the configurable `kyc.storage.file` property defaulting to `data/kyc-requests.json`.
- [x] 1.3 Remove the `JpaRepository`-based `KycRequestRepository` and the JPA-specific repository test.

## 2. Simplify the Stored Model

- [x] 2.1 Convert `KycRequest` from a JPA entity into a plain Jackson-compatible model, preferably under the existing domain package, while preserving exactly the current fields and lifecycle methods.
- [x] 2.2 Remove Jakarta Persistence annotations/imports and database-generated ID behavior, and add the minimal application-controlled ID support required by JSON storage.
- [x] 2.3 Verify JSON round trips preserve ID, submitted fields, `DocumentType`, `KycStatus`, and optional rejection reason without adding metadata or timestamps.

## 3. Implement JsonKycRepository

- [x] 3.1 Add the concrete `JsonKycRepository` using Spring's configured `ObjectMapper` and the configured local file path, without adding a repository interface or another JSON dependency.
- [x] 3.2 Implement parent-directory/file creation and load missing, zero-length, or whitespace-only files as empty collections.
- [x] 3.3 Load valid stored records at initialization, fail startup clearly for malformed non-empty JSON, and compute the next ID as one greater than the maximum stored ID.
- [x] 3.4 Implement synchronized create, lookup, descending-ID list, and update operations with distinct application-generated IDs.
- [x] 3.5 Persist each candidate collection through a temporary file and safe target replacement so failed writes do not leave partial JSON or incorrectly committed in-memory state.

## 4. Rewire the Service

- [x] 4.1 Update `KycRequestService` to depend directly on `JsonKycRepository` and remove all Spring transaction annotations/imports.
- [x] 4.2 Preserve request creation, lookup, status lookup, descending administrator listing, not-found behavior, and response mapping exactly as currently exposed.
- [x] 4.3 Persist successful approvals and rejections explicitly while preserving `PENDING → APPROVED`, `PENDING → REJECTED`, finalized-state conflicts, and optional rejection-reason normalization.
- [x] 4.4 Verify controllers, request/response DTOs, validation constraints, and the common API error contract require no behavioral changes.

## 5. Replace Persistence Tests

- [x] 5.1 Add temporary-filesystem repository tests for missing file creation and empty or whitespace-only file initialization.
- [x] 5.2 Add repository tests for first/subsequent numeric IDs, create persistence, retrieval, missing lookup, and descending-ID listing.
- [x] 5.3 Add repository tests proving approval and rejection updates, including optional reasons, are written to disk and invalid transitions leave storage unchanged through the service.
- [x] 5.4 Add restart tests that reconstruct repository state from the same file, retrieve unchanged records, and continue ID generation above the stored maximum.
- [x] 5.5 Add tests for malformed non-empty JSON startup failure and synchronized concurrent creates yielding unique IDs and a valid complete JSON collection.
- [x] 5.6 Adapt service and API integration tests to isolated temporary JSON files and rerun all existing endpoint, validation, transition, ordering, and error-contract cases.

## 6. Documentation and Verification

- [x] 6.1 Update `.gitignore` so generated local KYC JSON data cannot be committed accidentally.
- [x] 6.2 Update README setup and inspection instructions to remove H2/JPA/H2-console references and explain the storage path, automatic initialization, and restart persistence.
- [x] 6.3 Document that flat-file storage is single-process, small-dataset, non-production storage and that every endpoint remains unauthenticated and synthetic-data-only.
- [x] 6.4 Run the complete Maven test suite, inspect the dependency tree for removed database libraries, and verify all six existing REST endpoints and Postman requests remain compatible.
- [x] 6.5 Run strict validation for `simplify-kyc-json-storage` and confirm the implementation introduces no database, cache, event, broker, cloud-storage, or external-service functionality.
