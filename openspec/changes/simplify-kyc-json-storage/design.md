## Context

The implemented KYC POC currently follows `Controller → Service → Spring Data JpaRepository → Hibernate → H2`. Persistence introduces a JPA entity, Jakarta Persistence mappings, generated database IDs, transaction annotations, datasource/schema/console configuration, and JPA-specific tests. That infrastructure is functional but larger than the POC requires.

The refactor must preserve the six REST endpoints, DTOs, Jakarta Validation rules, HTTP statuses, common API error contract, `PENDING`-only review transitions, optional rejection reason, descending-ID administrator ordering, and synthetic-data warning. Only the persistence mechanism and its directly coupled code are in scope.

## Goals / Non-Goals

**Goals:**

- Reduce the runtime flow to `Controller → Service → JsonKycRepository → data/kyc-requests.json`.
- Remove Spring Data JPA, Hibernate, H2, Jakarta Persistence mappings, transaction management usage, and database configuration.
- Persist creates and review updates as readable JSON and recover them after application restart.
- Keep ID generation deterministic and preserve descending-ID listing.
- Protect one application process from corrupting the file during concurrent operations.
- Keep the implementation concrete and small, without introducing repository interfaces or enterprise architectural layers.
- Test filesystem behavior independently with temporary files while retaining existing service and API behavior coverage.

**Non-Goals:**

- Production-grade durability, transactions, recovery, encryption, access control, audit history, migrations, schema versioning, or backup.
- Cross-process or multi-instance coordination and distributed locking.
- Databases, caches, events, message brokers, cloud storage, or external services.
- Pagination, search, timestamps, document upload, or changes to REST/API behavior.
- Importing transient records from the current in-memory H2 database.

## Decisions

### Use one concrete JSON repository

Create `JsonKycRepository` as a Spring component with only the operations the service needs: create/save a new record, find by ID, list by descending ID, and persist an updated record. The service will depend directly on this concrete class.

No repository interface, generic CRUD abstraction, adapter layer, unit-of-work, or separate persistence service will be added. Those patterns provide little value when the POC has one aggregate and one storage implementation. Controllers and API DTOs remain unchanged.

### Convert the JPA entity into a plain model

Move or rename `entity/KycRequest.java` to a neutral model location such as `domain/KycRequest.java`, remove every `jakarta.persistence` annotation/import, and keep only the fields and lifecycle methods already required. Jackson-compatible construction or accessors will be provided with the smallest mechanism supported by the existing model.

The stored JSON record contains exactly: ID, full name, email, phone, address, date of birth, document type, document number, status, and optional rejection reason. No timestamps, persistence metadata, wrapper document, or schema/version fields will be added.

### Use Spring's existing Jackson support

Inject the application `ObjectMapper` into `JsonKycRepository` rather than adding another JSON library. `spring-boot-starter-web` already supplies Jackson and Spring Boot's Java time support, so no new Maven dependency is expected.

The storage path will be configurable with a simple property such as `kyc.storage.file=data/kyc-requests.json`. Tests will construct the repository with a temporary path so they never read or overwrite developer data.

### Load once and persist the complete collection

At repository initialization, create missing parent directories and the target file. Missing, zero-length, or whitespace-only content loads as an empty collection; otherwise deserialize the JSON array into memory. A malformed or unreadable non-empty file will fail application startup with a clear storage error instead of silently discarding data.

All repository operations use the in-memory collection for the lifetime of one process. Successful create, approval, and rejection mutations rewrite the complete collection before returning. This is intentionally suitable only for the expected small POC dataset.

Reading the file on every request was rejected because it adds repeated I/O and does not improve multi-process safety. Append-only records were rejected because approvals and rejections update existing records and would require replay logic.

### Generate IDs from stored state

During initialization, compute the next ID as `1` when storage is empty or `max(stored IDs) + 1` otherwise. Allocate and increment it only inside the repository synchronization boundary. IDs are never reused after deletions; deletion is not an exposed capability.

Database sequences and UUIDs were rejected because the existing public contract uses numeric IDs and the highest-ID strategy is sufficient for one-process POC storage.

### Serialize access and replace the target safely

Use one private lock or synchronized boundary around initialization, reads, ID allocation, mutations, and persistence. For a mutation, serialize the complete collection to a temporary file in the target directory and then replace the target file, preferring an atomic move where the local filesystem supports it and falling back to a normal replacement.

This mechanism prevents interleaved writes and partially written target files within one JVM. It does not claim safety when multiple application processes share the same file. Database locking, file-lock protocols, and distributed locks are explicitly out of scope.

### Keep API behavior outside the repository

`KycRequestService` continues to own not-found behavior, transition checks, rejection-reason normalization, and response mapping. It drops `@Transactional` annotations and calls `JsonKycRepository`. The JSON repository owns only ID assignment, storage lookup/listing, synchronized mutation persistence, and file initialization.

The existing `ApiErrorResponse` contract remains limited to validation, malformed request, not-found, and invalid-transition cases. Storage initialization failures prevent startup; unexpected runtime I/O failures are not converted into a new public error contract in this change.

### Replace persistence tests, retain behavior tests

Delete JPA slice/repository tests and add `JsonKycRepositoryTest` using a fresh temporary directory per test. Cover missing file creation, empty/whitespace file loading, create and ID generation, retrieval, descending listing, persisted approve/reject updates, reload through a second repository instance, malformed-file startup failure, and concurrent creates producing valid JSON with unique IDs.

Adapt service tests to the concrete JSON repository or use isolated temporary storage. Keep API integration tests and point their repository at a test-specific temporary file. Tests must verify that application restart persistence is represented by reconstructing the repository/application state against the same file.

## Files and Dependencies

**Remove:**

- Maven dependency `org.springframework.boot:spring-boot-starter-data-jpa`.
- Maven dependency `com.h2database:h2`.
- Transitive runtime use of Hibernate and Jakarta Persistence.
- `src/main/java/com/example/kyc/repository/KycRequestRepository.java`.
- `src/test/java/com/example/kyc/repository/KycRequestRepositoryTest.java`.
- All `spring.datasource.*`, `spring.jpa.*`, and `spring.h2.*` properties.
- JPA annotations/imports and database-generated ID configuration from `KycRequest`.
- Spring transaction annotations/imports from `KycRequestService`.

**Add:**

- `src/main/java/com/example/kyc/repository/JsonKycRepository.java`.
- `src/test/java/com/example/kyc/repository/JsonKycRepositoryTest.java`.
- Configurable `kyc.storage.file` property with default `data/kyc-requests.json`.
- Ignore rule for generated `data/kyc-requests.json` or the complete local `data/` directory.

**Change:**

- `pom.xml` to remove database dependencies.
- `src/main/java/com/example/kyc/entity/KycRequest.java`, likely moving it to `src/main/java/com/example/kyc/domain/KycRequest.java`, to become a Jackson-serializable plain model.
- `src/main/java/com/example/kyc/service/KycRequestService.java` to use `JsonKycRepository` and explicit persisted updates.
- Service and API tests to use isolated JSON files.
- `src/main/resources/application.properties`, `.gitignore`, and `README.md` for file-path configuration, removal of H2 instructions, storage limitations, and synthetic-data-only guidance.

## Risks / Trade-offs

- [A process crash can still occur between local filesystem operations] → Write a temporary file and replace the target; clearly disclaim database-grade durability.
- [Multiple application instances can overwrite one another] → Support one writing process only and document the limitation prominently.
- [The complete collection is held in memory and rewritten per mutation] → Keep this approach for a small POC; require a future storage change for scale.
- [Manual edits can produce invalid or semantically inconsistent JSON] → Fail startup on malformed non-empty JSON and treat the file as application-owned.
- [The file contains sensitive-looking KYC fields in plain text] → Require synthetic data, ignore generated data in Git, and prohibit production use.
- [No transactional rollback exists across memory and disk] → Persist a candidate snapshot before replacing in-memory state or restore the prior state if persistence fails.
- [Numeric IDs could overflow in an unrealistic long-running dataset] → Accept this POC limitation; no alternative identifier scheme is introduced.
- [Removing H2 eliminates the H2 console] → Document direct inspection of the JSON file as the intended POC replacement.

## Migration Plan

1. Record the current 40-test behavioral baseline before refactoring.
2. Remove JPA and H2 dependencies and replace database properties with the JSON storage path.
3. Convert `KycRequest` from a JPA entity to a plain model without changing its represented fields or lifecycle behavior.
4. Add `JsonKycRepository` with initialization, synchronized access, application-generated IDs, full-file persistence, and descending listing.
5. Update `KycRequestService` to use the concrete repository, remove transaction annotations, and explicitly persist approval/rejection changes.
6. Replace JPA repository tests with temporary-filesystem tests and adapt service/API tests to isolated storage.
7. Update README and ignore rules, run the complete Maven suite, and verify endpoint/Postman compatibility.
8. Do not migrate H2 records: the configured H2 database is in-memory and disposable, so no durable source data exists. Start JSON storage empty unless a developer supplies a valid synthetic JSON file.

Rollback restores the JPA/H2 dependencies, entity mappings, repository interface, transaction annotations, database properties, and JPA tests. Any JSON records created after the refactor are not automatically imported into H2.

## Open Questions

None required for implementation. The design chooses fail-fast startup for malformed non-empty JSON, a configurable default path, one-process synchronization, and no migration of disposable H2 data. Production durability, multi-instance access, encryption, schema evolution, and data recovery require a separate change.
