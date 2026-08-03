# json-kyc-storage Specification

## Purpose
TBD - created by archiving change simplify-kyc-json-storage. Update Purpose after archive.
## Requirements
### Requirement: Initialize local JSON storage
The system SHALL store KYC records in a local JSON file whose default path is `data/kyc-requests.json`. The system MUST create the parent directory and file automatically when they do not exist. A missing file, a newly created file, or an existing zero-length or whitespace-only file MUST be treated as an empty collection.

#### Scenario: Start with a missing storage file
- **WHEN** the application starts and the configured JSON storage file does not exist
- **THEN** the system creates the required directory and file and exposes an empty KYC collection

#### Scenario: Start with an empty storage file
- **WHEN** the application starts and the configured JSON storage file is zero-length or contains only whitespace
- **THEN** the system treats the file as an empty KYC collection without failing

### Requirement: Persist newly created KYC requests
The system SHALL assign each new KYC request a positive numeric ID in the application, starting at `1` for empty storage and otherwise using one greater than the highest stored ID. The system MUST persist the complete created record to the JSON file before reporting creation as successful.

#### Scenario: Create the first request
- **WHEN** a valid KYC request is created while storage is empty
- **THEN** the system assigns ID `1`, status `PENDING`, writes the record to the JSON file, and returns the created request

#### Scenario: Create after stored records
- **WHEN** a valid KYC request is created and the highest stored ID is `7`
- **THEN** the system assigns ID `8` and persists the new request without changing existing records

### Requirement: Retrieve records from JSON storage
The system SHALL make records loaded from the JSON file available to existing request and status lookup operations using their numeric IDs. A lookup for an absent ID MUST continue to produce the existing `KYC_REQUEST_NOT_FOUND` API error.

#### Scenario: Retrieve a stored request
- **WHEN** a request lookup references an ID present in JSON storage
- **THEN** the system returns the complete stored KYC record

#### Scenario: Retrieve a missing request
- **WHEN** a request or status lookup references an ID absent from JSON storage
- **THEN** the system returns the existing HTTP 404 `KYC_REQUEST_NOT_FOUND` response

### Requirement: List stored records deterministically
The system SHALL return all stored KYC records ordered by numeric ID descending. Empty JSON storage MUST produce an empty collection.

#### Scenario: List stored requests
- **WHEN** JSON storage contains requests with IDs `1`, `3`, and `2`
- **THEN** the administrator list returns the requests in ID order `3`, `2`, `1`

#### Scenario: List empty storage
- **WHEN** JSON storage contains no KYC records
- **THEN** the administrator list returns an empty collection

### Requirement: Persist review updates
The system MUST write successful approval and rejection changes to the JSON file before reporting the operation as successful. Approval and rejection MUST retain the existing transition rules and optional rejection-reason behavior.

#### Scenario: Persist approval
- **WHEN** an administrator approves a stored `PENDING` request
- **THEN** the system writes status `APPROVED` to the JSON file and returns the updated request

#### Scenario: Persist rejection with a reason
- **WHEN** an administrator rejects a stored `PENDING` request with a reason
- **THEN** the system writes status `REJECTED` and the reason to the JSON file and returns the updated request

#### Scenario: Persist rejection without a reason
- **WHEN** an administrator rejects a stored `PENDING` request without a reason
- **THEN** the system writes status `REJECTED` with no rejection reason to the JSON file and returns the updated request

#### Scenario: Leave storage unchanged after an invalid transition
- **WHEN** an administrator attempts to approve or reject a finalized request
- **THEN** the system returns the existing HTTP 409 `INVALID_STATUS_TRANSITION` response and does not change the JSON file

### Requirement: Preserve records across application restarts
The system SHALL load previously persisted KYC records when a new application process starts with the same configured JSON file. ID generation after restart MUST continue from one greater than the highest stored ID.

#### Scenario: Retrieve after restart
- **WHEN** the application restarts after a request was persisted and uses the same JSON file
- **THEN** the persisted request remains retrievable with the same fields, ID, status, and rejection reason

#### Scenario: Create after restart
- **WHEN** the application restarts with existing records and a new request is submitted
- **THEN** the new request receives an ID greater than every stored ID and all records remain persisted

### Requirement: Synchronize in-process file access
The system MUST serialize JSON repository reads and writes with one simple in-process synchronization mechanism. Each mutation MUST replace the complete stored collection safely so concurrent requests handled by one application instance do not interleave writes or produce a partially written target file.

#### Scenario: Concurrent creates in one process
- **WHEN** multiple valid create operations reach one application instance concurrently
- **THEN** each operation receives a distinct numeric ID and the JSON file contains every successfully created record as valid JSON

#### Scenario: Concurrent review and read in one process
- **WHEN** a read occurs while one application instance is persisting an approval or rejection
- **THEN** the read observes a complete collection before or after the update and the JSON file remains valid

### Requirement: Fail clearly for malformed JSON storage
The repository SHALL fail with a descriptive error when the storage file is non-empty but contains invalid or malformed JSON. The repository MUST NOT silently treat malformed non-empty content as an empty collection.

#### Scenario: Read malformed non-empty storage
- **WHEN** the repository reads a non-empty storage file containing invalid or malformed JSON
- **THEN** the repository fails with a descriptive error and does not treat the stored content as an empty collection

### Requirement: Limit storage to POC use
The system MUST document that JSON flat-file storage is not production-grade, is safe only within one application process, and MUST be used only with synthetic data. The implementation MUST NOT introduce a database, cache, event system, message broker, cloud storage, or external persistence service.

#### Scenario: Review operating documentation
- **WHEN** a developer reads the application documentation
- **THEN** the documentation warns against real KYC data, production deployment, and multiple concurrently writing application instances
