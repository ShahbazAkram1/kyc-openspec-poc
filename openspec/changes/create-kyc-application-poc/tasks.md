## 1. Project Setup

- [x] 1.1 Create the Java 21 Maven project and Spring Boot 3 application entry point.
- [x] 1.2 Configure Spring Web, Spring Data JPA, Jakarta Validation, H2, and Spring Boot test dependencies.
- [x] 1.3 Add local H2 datasource and JPA settings suitable for the disposable POC.

## 2. Domain and Persistence

- [x] 2.1 Define `DocumentType` (`CNIC`, `PASSPORT`) and `KycStatus` (`PENDING`, `APPROVED`, `REJECTED`) enums.
- [x] 2.2 Implement the `KycRequest` JPA entity with exactly the specified submitted fields, generated ID, status, and nullable rejection reason; do not add timestamps, audit history, or file metadata.
- [x] 2.3 Implement the Spring Data JPA repository, including descending-ID retrieval for the admin list, and verify persistence and ordering with repository tests.

## 3. API Contracts and Error Handling

- [x] 3.1 Create submission, rejection, full-request response, and status response DTOs; require non-blank fields, valid email, and past date of birth without phone or document-number regex rules.
- [x] 3.2 Define domain exceptions for missing requests and invalid lifecycle transitions.
- [x] 3.3 Create the common error DTO with `status`, `code`, `message`, and validation-only `fieldErrors`, without timestamps or implementation details.
- [x] 3.4 Add centralized exception handling for validation (`VALIDATION_ERROR`), malformed input (`MALFORMED_REQUEST`), missing records (`KYC_REQUEST_NOT_FOUND`), and conflict transitions (`INVALID_STATUS_TRANSITION`) using the specified HTTP statuses.

## 4. KYC Application Service

- [x] 4.1 Implement request submission so server-controlled fields are initialized with a generated ID and `PENDING` status.
- [x] 4.2 Implement request retrieval, status retrieval, and listing of all persisted requests ordered by ID descending.
- [x] 4.3 Implement transactional approval that permits only `PENDING` to `APPROVED`.
- [x] 4.4 Implement transactional rejection that permits only `PENDING` to `REJECTED` and persists an optional rejection reason.
- [x] 4.5 Add service tests covering successful operations, missing IDs, both terminal transitions, optional rejection reasons, and rejected repeat or reverse transitions.

## 5. REST Endpoints

- [x] 5.1 Implement `POST /api/kyc-requests` with validation and HTTP 201 creation behavior.
- [x] 5.2 Implement `GET /api/kyc-requests/{id}` and `GET /api/kyc-requests/{id}/status`.
- [x] 5.3 Implement `GET /api/admin/kyc-requests`.
- [x] 5.4 Implement the explicit `POST /api/admin/kyc-requests/{id}/approve` action with no body and `POST /api/admin/kyc-requests/{id}/reject` action with an optional body/reason, without a general status-update endpoint.

## 6. Acceptance Verification

- [x] 6.1 Add API tests for valid CNIC and passport submissions, required/non-blank validation, valid email, past date of birth, and acceptance of non-blank phone and document values without extra format rules.
- [x] 6.2 Add API tests for request lookup, status lookup, and their not-found responses.
- [x] 6.3 Add API tests for empty and descending-ID admin lists, bodyless approval, rejection with a reason and with omitted or empty bodies, missing requests, and all repeated, reverse, or cross-final-state conflicts.
- [x] 6.4 Add API contract tests for the common error shape and each specified status/code/`fieldErrors` combination.
- [x] 6.5 Run the complete Maven test suite and document that all unauthenticated endpoints are demonstration-only and must be exercised exclusively with synthetic data.
