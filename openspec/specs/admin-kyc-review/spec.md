# admin-kyc-review Specification

## Purpose
TBD - created by archiving change create-kyc-application-poc. Update Purpose after archive.
## Requirements
### Requirement: List all KYC requests
The system SHALL allow an administrator to retrieve all persisted KYC requests, including each request's submitted fields, current status, and rejection reason when one exists. The system MUST order the results by numeric request ID descending so the newest request is first.

#### Scenario: List populated requests
- **WHEN** an administrator requests all KYC requests and requests have been persisted
- **THEN** the system returns every persisted KYC request ordered by request ID descending

#### Scenario: List when no requests exist
- **WHEN** an administrator requests all KYC requests and none have been persisted
- **THEN** the system returns an empty collection

### Requirement: Approve a pending KYC request
The system SHALL expose approval as `POST /api/admin/kyc-requests/{id}/approve` with no request body and allow an administrator to change an existing KYC request only from `PENDING` to `APPROVED`. `APPROVED` and `REJECTED` are final statuses; approval MUST NOT perform repeated, reverse, or cross-final-state transitions.

#### Scenario: Approve a pending request
- **WHEN** an administrator approves an existing KYC request whose status is `PENDING`
- **THEN** the system persists status `APPROVED` and returns the updated request

#### Scenario: Approve a missing request
- **WHEN** an administrator attempts to approve a KYC request that does not exist
- **THEN** the system returns a not-found response

#### Scenario: Approve a finalized request
- **WHEN** an administrator attempts to approve a KYC request whose status is `APPROVED` or `REJECTED`
- **THEN** the system rejects the transition with a conflict response and leaves the request unchanged

### Requirement: Reject a pending KYC request
The system SHALL expose rejection as `POST /api/admin/kyc-requests/{id}/reject` and allow an administrator to change an existing KYC request only from `PENDING` to `REJECTED`. The request body and its rejection reason are both optional; an omitted or empty body means no reason. When a reason is provided, the system SHALL persist and return it. `APPROVED` and `REJECTED` are final statuses; rejection MUST NOT perform repeated, reverse, or cross-final-state transitions.

#### Scenario: Reject a pending request with a reason
- **WHEN** an administrator rejects an existing pending KYC request and provides a rejection reason
- **THEN** the system persists status `REJECTED` with the reason and returns the updated request

#### Scenario: Reject a pending request without a reason
- **WHEN** an administrator rejects an existing pending KYC request with an omitted or empty request body
- **THEN** the system persists status `REJECTED` with no rejection reason and returns the updated request

#### Scenario: Reject a missing request
- **WHEN** an administrator attempts to reject a KYC request that does not exist
- **THEN** the system returns a not-found response

#### Scenario: Reject a finalized request
- **WHEN** an administrator attempts to reject a KYC request whose status is `APPROVED` or `REJECTED`
- **THEN** the system rejects the transition with a conflict response and leaves the request unchanged
