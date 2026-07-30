## Context

This change plans a greenfield KYC application proof of concept. It needs a small REST API that supports customer submission and lookup plus administrator review, while persisting data locally and remaining simple to run and test. There is no existing application architecture or production data to preserve.

The implementation is constrained to Java 21, Spring Boot 3, Maven, Spring Web, Spring Data JPA, Jakarta Validation, H2 Database, and JUnit 5. Authentication and real identity-verification integrations are intentionally excluded. Consequently, both customer and administrator endpoints are unauthenticated demonstration surfaces and must be exercised only with synthetic data.

## Goals / Non-Goals

**Goals:**

- Provide a layered Spring Boot REST application for all specified customer and administrator operations.
- Persist the complete KYC request lifecycle in H2 through Spring Data JPA.
- Validate request input at the API boundary and return consistent HTTP errors.
- Enforce one-way transitions from `PENDING` to either `APPROVED` or `REJECTED`.
- Cover validation, successful operations, missing records, and invalid transitions with JUnit 5 tests.

**Non-Goals:**

- Authentication, authorization, roles, or JWT.
- Actual document files, OCR, facial recognition, or document verification.
- External KYC services, notifications, or cloud deployment.
- Production database configuration, timestamps, audit history, pagination, search, locking, or workflow reassignment.
- Phone, CNIC, passport, or document-number format rules beyond required non-blank values.

## Decisions

### Use a conventional layered Spring Boot application

The application will separate REST controllers, application service logic, JPA persistence, API DTOs, domain entities/enums, and exception handling. Controllers will handle HTTP mapping and validation, the service will own lifecycle rules, and repositories will own persistence.

This keeps transition rules independently testable and avoids placing business behavior in controllers or JPA entities. A more elaborate ports-and-adapters architecture was considered but rejected because it adds ceremony without proportional value for this POC.

### Model one persisted KYC request aggregate

A `KycRequest` entity will hold a generated numeric ID, full name, email, phone, address, date of birth, document type, document number, status, and nullable rejection reason. `DocumentType` will be an enum with `CNIC` and `PASSPORT`; `KycStatus` will be an enum with `PENDING`, `APPROVED`, and `REJECTED`, persisted as strings.

Submission will always create the aggregate in `PENDING`; clients cannot choose status or rejection reason during creation. A single-table model was selected over separate customer, document, and review tables because the requested data and lifecycle form one small aggregate with no file or audit-history requirements.

No created/updated timestamps, audit records, file references, or other persistence fields will be added. Those concerns require an explicit specification update.

### Expose focused REST resources

The planned API surface is:

- `POST /api/kyc-requests` to submit a request.
- `GET /api/kyc-requests/{id}` to retrieve a request.
- `GET /api/kyc-requests/{id}/status` to retrieve a compact status response.
- `GET /api/admin/kyc-requests` to list all requests.
- `POST /api/admin/kyc-requests/{id}/approve` to approve a pending request, with no request body.
- `POST /api/admin/kyc-requests/{id}/reject` to reject a pending request, accepting an optional JSON body with an optional rejection reason; an omitted or empty body means no reason.

Creation will return HTTP 201, successful reads and review actions HTTP 200, validation failures HTTP 400, missing requests HTTP 404, and attempts to transition a finalized request HTTP 409. `POST` is intentional for approve and reject because each endpoint invokes a domain action and is not an idempotent replacement of a resource representation. Explicit action endpoints were selected instead of a general status update endpoint so clients cannot request arbitrary or reverse transitions.

The only allowed transitions are `PENDING` to `APPROVED` and `PENDING` to `REJECTED`. Both `APPROVED` and `REJECTED` are final; no repeated, reverse, or cross-final-state transition is permitted. Rejection reason remains optional.

The administrator list will be ordered by numeric request ID descending, so the most recently created request appears first and output is deterministic without adding timestamps. Pagination is not part of this POC.

### Use DTOs and centralized error mapping

Dedicated submission, rejection, full-response, status-response, and error-response DTOs will prevent persistence details from becoming the public API contract. Jakarta Validation will enforce non-null/non-blank values for all required fields, valid email syntax, and a past date of birth. Enum deserialization will restrict document type to `CNIC` or `PASSPORT`. The POC will not add regex or country-specific formatting rules for phone, CNIC, passport, or document number.

A global exception handler will return one JSON error shape for every handled API error:

- `status`: HTTP status number.
- `code`: stable machine-readable code.
- `message`: human-readable summary.
- `fieldErrors`: object mapping field names to validation messages; present as a non-empty object only for field validation errors and otherwise omitted.

The mappings are: field validation or malformed input → HTTP 400 with code `VALIDATION_ERROR` or `MALFORMED_REQUEST`; missing request → HTTP 404 with code `KYC_REQUEST_NOT_FOUND`; invalid finalized-state transition → HTTP 409 with code `INVALID_STATUS_TRANSITION`. The error contract deliberately contains no timestamp, stack trace, or implementation details. Returning raw entities and relying on default framework errors was rejected because it couples the API to persistence and produces less predictable contracts.

### Use H2 and repository-backed integration tests

H2 will provide local persistence with schema generation suitable for a disposable POC. Tests will use JUnit 5 and Spring Boot's test support, combining focused service tests for lifecycle logic with web-layer or end-to-end integration tests for request validation and HTTP response behavior.

An external database and containerized test infrastructure were considered unnecessary because production deployment and database portability are outside scope.

## Risks / Trade-offs

- [H2 behavior can differ from a production relational database] → Keep persistence mappings conventional and explicitly document that production database compatibility is not proven by this POC.
- [No authentication means all endpoints, including administrator actions, are publicly callable] → Label the API as demonstration-only, use synthetic data exclusively, and do not deploy it as a production service.
- [Concurrent review requests are not protected by an explicit locking strategy] → Accept this POC limitation; adding locking requires a future specification change.
- [Returning every request will not scale] → Accept this for the POC; pagination and filtering remain explicit non-goals.
- [Persisting personal data in a local database still creates privacy exposure] → Use synthetic test data and treat H2 contents as disposable development data.

## Migration Plan

No migration of existing data is required. Implementation will create the Maven project and application schema from scratch, then verify the API against a fresh H2 database. Rollback consists of removing the new application artifacts because no external data or integrations are changed.

## Open Questions

None for the POC. Production concerns such as identifier strategy, database choice, timestamps, audit history, access control, locking, pagination, and data-retention rules require separate specification changes before real-world use.
