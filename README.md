# KYC Spring Boot POC

A small Java 21 and Spring Boot 3 REST application demonstrating customer KYC submission and administrator review. Requests are stored in a local JSON flat file and follow this lifecycle:

```text
PENDING ──> APPROVED
    └─────> REJECTED
```

`APPROVED` and `REJECTED` are final states.

> **Demonstration-only warning:** Every customer and administrator endpoint is unauthenticated. Use synthetic data exclusively. Do not deploy this application or submit real personal, CNIC, passport, phone, address, or identity-document data.

## Prerequisites

- JDK 21
- Maven 3.9+

Confirm Maven uses Java 21:

```bash
mvn -version
```

## Run the application

```bash
mvn spring-boot:run
```

The API starts at `http://localhost:8080`.

Run all tests:

```bash
mvn test
```

## JSON storage

Records are stored by default in:

```text
data/kyc-requests.json
```

The application creates the directory and file automatically. A missing, empty, or whitespace-only file starts as an empty collection. Creates, approvals, and rejections are written to the file, and records remain available after an application restart. Numeric IDs continue from one greater than the highest stored ID.

To use a different location:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--kyc.storage.file=/tmp/kyc-poc.json
```

The file can be opened directly to inspect synthetic POC records.

> **Storage limitation:** This flat-file repository is not production-grade. It keeps the complete small dataset in memory, rewrites it after each mutation, and synchronizes access only inside one application process. Do not run multiple writing application instances against the same file. It provides no database transactions, encryption, access control, backup, or recovery guarantees.

## API endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/kyc-requests` | Submit a KYC request |
| `GET` | `/api/kyc-requests/{id}` | Get a request by ID |
| `GET` | `/api/kyc-requests/{id}/status` | Get current status |
| `GET` | `/api/admin/kyc-requests` | List all requests by ID descending |
| `POST` | `/api/admin/kyc-requests/{id}/approve` | Approve a pending request; no body |
| `POST` | `/api/admin/kyc-requests/{id}/reject` | Reject a pending request; body optional |

The admin endpoints are labels only; there is no authentication or authorization in this POC.

## Submit a request

`documentType` must be `CNIC` or `PASSPORT`. Required text fields must be non-blank, email must be valid, and `dateOfBirth` must be in the past. Phone and document number deliberately have no regex or country-specific format rules.

```bash
curl -X POST http://localhost:8080/api/kyc-requests \
  -H 'Content-Type: application/json' \
  -d '{
    "fullName": "Synthetic Customer",
    "email": "synthetic@example.test",
    "phone": "synthetic-phone",
    "address": "Synthetic address",
    "dateOfBirth": "1990-01-01",
    "documentType": "CNIC",
    "documentNumber": "SYNTHETIC-CNIC"
  }'
```

Response (`201 Created`):

```json
{
  "id": 1,
  "fullName": "Synthetic Customer",
  "email": "synthetic@example.test",
  "phone": "synthetic-phone",
  "address": "Synthetic address",
  "dateOfBirth": "1990-01-01",
  "documentType": "CNIC",
  "documentNumber": "SYNTHETIC-CNIC",
  "status": "PENDING"
}
```

## Retrieve a request or status

```bash
curl http://localhost:8080/api/kyc-requests/1
curl http://localhost:8080/api/kyc-requests/1/status
```

Status response:

```json
{
  "id": 1,
  "status": "PENDING"
}
```

## List requests

```bash
curl http://localhost:8080/api/admin/kyc-requests
```

The response is an array ordered by numeric ID descending, with the newest request first.

## Approve a request

Approval intentionally uses an explicit `POST` action and accepts no request body:

```bash
curl -X POST http://localhost:8080/api/admin/kyc-requests/1/approve
```

## Reject a request

Reject with a reason:

```bash
curl -X POST http://localhost:8080/api/admin/kyc-requests/1/reject \
  -H 'Content-Type: application/json' \
  -d '{"rejectionReason":"Synthetic verification mismatch"}'
```

Reject without a reason:

```bash
curl -X POST http://localhost:8080/api/admin/kyc-requests/1/reject
```

An omitted body, empty body, `{}`, `{"rejectionReason":null}`, or a blank reason rejects the pending request without storing a rejection reason.

## Error responses

All handled errors contain `status`, `code`, and `message`. Only field-validation errors contain `fieldErrors`. Responses do not expose timestamps, stack traces, or implementation details.

Field validation (`400`):

```json
{
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "fieldErrors": {
    "email": "Email must be valid"
  }
}
```

Malformed JSON, incompatible values, or unsupported enums (`400`):

```json
{
  "status": 400,
  "code": "MALFORMED_REQUEST",
  "message": "Request body is malformed"
}
```

Missing request (`404`):

```json
{
  "status": 404,
  "code": "KYC_REQUEST_NOT_FOUND",
  "message": "KYC request not found: 999"
}
```

Attempt to change a finalized request (`409`):

```json
{
  "status": 409,
  "code": "INVALID_STATUS_TRANSITION",
  "message": "Cannot change KYC request status from APPROVED to REJECTED"
}
```

## Postman

Import [postman/KYC-POC.postman_collection.json](postman/KYC-POC.postman_collection.json). The collection defines `baseUrl` as `http://localhost:8080` and stores the ID returned by submission in `kycRequestId`.
