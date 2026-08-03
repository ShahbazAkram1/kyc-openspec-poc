# customer-kyc-requests Specification

## Purpose
TBD - created by archiving change create-kyc-application-poc. Update Purpose after archive.
## Requirements
### Requirement: Submit a KYC request
The system SHALL allow a customer to submit a KYC request containing full name, email, phone, address, date of birth, document type, and document number. The document type MUST be either `CNIC` or `PASSPORT`. The system SHALL assign a unique request ID, set the initial status to `PENDING`, persist the request, and return the created request.

#### Scenario: Submit a valid CNIC request
- **WHEN** a customer submits all required fields with document type `CNIC` and a valid date of birth in the past
- **THEN** the system persists the request with a unique ID and status `PENDING` and returns the created request

#### Scenario: Submit a valid passport request
- **WHEN** a customer submits all required fields with document type `PASSPORT` and a valid date of birth in the past
- **THEN** the system persists the request with a unique ID and status `PENDING` and returns the created request

### Requirement: Validate KYC request input
The system MUST require full name, email, phone, address, date of birth, document type, and document number. Text fields MUST be non-blank, email MUST have a valid email format, date of birth MUST be a past date, and document type MUST be `CNIC` or `PASSPORT`. The system MUST NOT impose regex, country-specific, or other format validation on phone or document number.

#### Scenario: Reject a missing required field
- **WHEN** a customer submits a KYC request with any required field blank or absent
- **THEN** the system rejects the request with a validation error and does not persist it

#### Scenario: Reject an invalid email
- **WHEN** a customer submits a KYC request with an invalid email format
- **THEN** the system rejects the request with a validation error and does not persist it

#### Scenario: Reject a non-past date of birth
- **WHEN** a customer submits a KYC request with a date of birth equal to or later than the current date
- **THEN** the system rejects the request with a validation error and does not persist it

#### Scenario: Reject an unsupported document type
- **WHEN** a customer submits a KYC request with a document type other than `CNIC` or `PASSPORT`
- **THEN** the system rejects the request as malformed input with HTTP 400 and code `MALFORMED_REQUEST` and does not persist it

#### Scenario: Accept non-blank phone and document values without extra format rules
- **WHEN** a customer submits non-blank phone and document-number values with all other fields valid
- **THEN** the system does not reject the submission based on phone, CNIC, passport, or document-number formatting

### Requirement: View a KYC request by ID
The system SHALL allow a customer to retrieve the complete persisted representation of a KYC request by its unique ID.

#### Scenario: Retrieve an existing request
- **WHEN** a customer requests a KYC request using an existing ID
- **THEN** the system returns that request including its submitted fields, current status, and rejection reason when one exists

#### Scenario: Retrieve a missing request
- **WHEN** a customer requests a KYC request using an ID that does not exist
- **THEN** the system returns a not-found response

### Requirement: Check current KYC status
The system SHALL allow a customer to retrieve the current status of a KYC request by its unique ID. The returned status MUST be `PENDING`, `APPROVED`, or `REJECTED`.

#### Scenario: Check status of an existing request
- **WHEN** a customer requests the status of an existing KYC request
- **THEN** the system returns the request ID and its current status

#### Scenario: Check status of a missing request
- **WHEN** a customer requests the status of a KYC request that does not exist
- **THEN** the system returns a not-found response

### Requirement: Return consistent API errors
The system MUST return handled API errors as JSON containing numeric `status`, machine-readable `code`, and human-readable `message`. Field validation errors MUST additionally contain a non-empty `fieldErrors` object mapping field names to validation messages. `fieldErrors` MUST be omitted for malformed input, missing records, and invalid status transitions. Error responses MUST NOT contain timestamps, stack traces, or implementation details.

#### Scenario: Return field validation errors
- **WHEN** an API request fails field validation
- **THEN** the system returns HTTP 400 with code `VALIDATION_ERROR` and a non-empty `fieldErrors` object

#### Scenario: Return malformed input errors
- **WHEN** an API request contains malformed JSON, an incompatible value type, or an unsupported enum value
- **THEN** the system returns HTTP 400 with code `MALFORMED_REQUEST` and omits `fieldErrors`

#### Scenario: Return missing-record errors
- **WHEN** an API operation references a KYC request that does not exist
- **THEN** the system returns HTTP 404 with code `KYC_REQUEST_NOT_FOUND` and omits `fieldErrors`

#### Scenario: Return invalid-transition errors
- **WHEN** an administrator attempts to change a finalized KYC request
- **THEN** the system returns HTTP 409 with code `INVALID_STATUS_TRANSITION` and omits `fieldErrors`
