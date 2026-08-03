# KYC OpenSpec POC — Client Delivery

## Deliverables

- Completed simple KYC REST application.
- OpenSpec proposal, specifications, design, and completed implementation tasks.
- JSON flat-file persistence with restart durability for POC use.
- Automated repository, service, and API tests.
- Postman collection for all endpoints.
- Runtime and restart smoke-test verification.
- OpenSpec vs GitHub Spec Kit comparison and use-case recommendation.

## Project status

- Application implementation: complete.
- Automated tests: 48 passing, 0 failures.
- `create-kyc-application-poc`: complete and strictly valid.
- `simplify-kyc-json-storage`: complete and strictly valid.
- Initial Git commit: `eb0c1ba9f3f7149d4968bcc3b35cfc502d5bb34f`.

## How to review

1. Read [README.md](README.md) for setup, API usage, storage limitations, and curl examples.
2. Read [docs/openspec-vs-spec-kit-comparison.md](docs/openspec-vs-spec-kit-comparison.md) for the comparison analysis.
3. Import [postman/KYC-POC.postman_collection.json](postman/KYC-POC.postman_collection.json) to exercise the API.
4. Review `openspec/changes/` for the complete planning and decision history.

## Run locally

```bash
mvn clean test
mvn spring-boot:run
```

The API starts at `http://localhost:8080`. Runtime data is written to `data/kyc-requests.json` and is ignored by Git.

## Important limitation

This is an unauthenticated, synthetic-data-only POC. JSON flat-file storage is single-process and not production-grade. Do not use real customer, CNIC, passport, address, phone, or identity-document data.
