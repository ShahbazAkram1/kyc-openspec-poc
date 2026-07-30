## Why

The KYC POC currently carries database infrastructure that is disproportionate to its demonstration-only scope. Replacing H2, Hibernate, and Spring Data JPA with a local JSON file keeps the existing API behavior while making persistence easier to understand, run, and inspect.

## What Changes

- Replace database-backed persistence with the direct flow `Controller → Service → JsonKycRepository → local JSON file`.
- Store all KYC records in a configurable local file, defaulting to `data/kyc-requests.json`.
- Create the storage file when it is absent and treat a missing or empty file as an empty collection.
- Generate numeric request IDs in the application and preserve them across restarts by deriving the next ID from stored records.
- Persist creation, approval, and rejection updates to the JSON file.
- Serialize access with a simple in-process synchronization mechanism so concurrent writes from one application instance do not corrupt the file.
- Remove Spring Data JPA, Hibernate, H2, JPA mappings, transaction annotations, datasource configuration, and database-specific tests.
- Keep all REST endpoints, validation rules, status transitions, response shapes, error behavior, descending-ID administrator ordering, and synthetic-data warnings unchanged.
- Document that flat-file storage is a POC mechanism and is not suitable for production, multiple application instances, large datasets, or real KYC data.
- Do not add persistence interfaces, ports/adapters, databases, caching, events, brokers, cloud storage, or external services.

## Capabilities

### New Capabilities

- `json-kyc-storage`: Local JSON file initialization, numeric ID generation, synchronized persistence, update durability, deterministic listing, and restart recovery for KYC records.

### Modified Capabilities

None. The customer and administrator API requirements remain behaviorally unchanged.

## Impact

- Persistence changes from H2/JPA to a concrete `JsonKycRepository` that uses Jackson and the local filesystem.
- `pom.xml` removes `spring-boot-starter-data-jpa` and H2; JSON support remains available through Spring Web's Jackson dependencies.
- `KycRequest` becomes a plain Java domain/storage model without Jakarta Persistence annotations.
- `KycRequestService` stops using Spring transaction management and calls the JSON repository directly.
- Datasource, Hibernate, schema-generation, and H2 console settings are removed; a JSON storage path setting is added.
- JPA repository tests are replaced with filesystem-focused tests using isolated temporary files; API and service behavior tests remain.
- README and ignore rules are updated to explain local storage, exclude generated KYC data, and retain the synthetic-data-only warning.
