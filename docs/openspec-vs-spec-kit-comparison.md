# OpenSpec vs GitHub Spec Kit

## Executive summary

This comparison is based on the completed KYC proof of concept in this repository plus a review of the current official OpenSpec and GitHub Spec Kit documentation.

For this small KYC POC, **OpenSpec was the better fit**. It added enough structure to agree on requirements, design, acceptance scenarios, and implementation tasks without forcing a large process around a small application. It also handled a major architecture change—from H2/JPA to JSON flat-file storage—cleanly through a second change proposal.

**Spec Kit is the stronger choice when governance, repeatable phase gates, formal project principles, deeper clarification, and cross-artifact quality analysis are more important than speed and workflow flexibility.**

The practical recommendation is:

- Use **OpenSpec** for small-to-medium features, POCs, brownfield changes, iterative product work, and teams that want lightweight specification discipline.
- Use **Spec Kit** for larger greenfield initiatives, regulated or high-risk work, multi-team programs, and projects that need a constitution, formal review gates, checklists, and systematic consistency analysis.

## Scope and methodology

### Directly observed

OpenSpec was used end to end in this repository to:

1. Propose a simple KYC application.
2. Define customer and administrator behavior through acceptance scenarios.
3. Produce a technical design and implementation checklist.
4. Implement and verify the application.
5. Review and refine ambiguous requirements before coding.
6. Propose and implement a second change replacing H2/JPA with JSON flat-file storage.
7. Validate both changes strictly and track every implementation task to completion.

### Documentation-based

Spec Kit was not used to implement a second copy of this KYC application. Its assessment below is therefore based on its official workflow, templates, commands, and documented capabilities rather than a claim of an identical hands-on experiment.

This distinction matters: conclusions about OpenSpec include direct project evidence; conclusions about Spec Kit describe how its documented process would affect a POC of this size.

## KYC POC delivered with OpenSpec

The completed POC includes:

- Java 21, Spring Boot 3, Maven, Spring Web, Jakarta Validation, and JUnit 5.
- Customer submission, retrieval, and status endpoints.
- Administrator listing, approval, and rejection endpoints.
- JSON persistence through `Controller → Service → JsonKycRepository → data/kyc-requests.json`.
- Automatic file creation, application-generated numeric IDs, restart persistence, descending-ID listing, synchronized writes, and temporary-file replacement.
- Stable validation, transition, and API error contracts.
- Synthetic-data-only and non-production warnings.
- 48 passing tests.

Two OpenSpec changes capture the project history:

- `create-kyc-application-poc`: initial application behavior and implementation.
- `simplify-kyc-json-storage`: refactoring from H2/JPA to JSON flat-file storage.

Both changes are complete and pass strict validation.

## Workflow comparison

| Area | OpenSpec | GitHub Spec Kit |
|---|---|---|
| Primary philosophy | Lightweight, fluid, iterative specification of changes | Structured, intent-driven development through explicit phases |
| Typical flow | Explore or propose → specs/design → tasks → apply → verify/archive | Constitution → specify → clarify → plan → checklist → tasks → analyze → implement/converge |
| Unit of work | A change folder with proposal, delta specs, design, and tasks | A feature specification with plan, supporting artifacts, and tasks |
| Governance | Optional project configuration and customizable schemas | Constitution provides explicit non-negotiable project principles |
| Iteration | Artifacts can be revised fluidly when requirements change | Earlier phases can be revisited, but the default workflow is more phase-oriented |
| Quality controls | Artifact dependencies, acceptance scenarios, task tracking, strict validation | Clarification, quality checklists, cross-artifact analysis, prerequisites, and implementation gates |
| Brownfield suitability | Strong emphasis on existing projects and scoped changes | Supported, but the default mental model is more comprehensive and feature/project oriented |
| Greenfield suitability | Good, especially when the team wants a light process | Strong when foundational principles and detailed planning are needed from day one |
| Setup | Node-based OpenSpec CLI and generated agent integrations | Python/`uv`-based Specify CLI and generated agent integrations |
| Agent support | Broad multi-agent/tool support | Broad multi-agent/tool support |
| Customization | Configurable schemas, profiles, and change artifacts | Presets, templates, scripts, extensions, and workflow automation |
| Process overhead | Lower by default | Higher by default, with more explicit quality stages |
| Best fit | Fast, iterative work with enough traceability | Governed, repeatable delivery with deeper formal controls |

## OpenSpec: strengths observed in the POC

### 1. Low ceremony for a small application

The initial change produced only the artifacts needed to make implementation safe: proposal, capability specifications, design, and tasks. This was appropriate for a six-endpoint POC.

### 2. Testable requirements

Acceptance scenarios made important details explicit before implementation, including:

- Initial `PENDING` status.
- Only `PENDING → APPROVED` and `PENDING → REJECTED` transitions.
- Optional rejection reasons.
- Descending numeric ID ordering.
- Exact validation and error behavior.

These scenarios mapped directly to repository, service, and API tests.

### 3. Effective handling of changed requirements

The client later rejected the H2/JPA architecture. A second OpenSpec change isolated the refactor without rewriting the original project history. It documented what would remain stable, what would be removed, migration steps, risks, new persistence scenarios, and implementation tasks.

This was the strongest practical result: OpenSpec worked well not only for initial planning but also for a significant brownfield-style change.

### 4. Traceable task completion

The JSON refactor had 26 trackable tasks. The apply workflow exposed incomplete work, and the final state showed 26/26 complete. This reduced the risk of forgetting documentation, dependency removal, temporary-file safety, restart tests, or validation.

### 5. Strict validation

Both changes passed strict OpenSpec validation. Validation caught structural issues independently of application tests and made the planning artifacts reviewable as first-class deliverables.

### 6. Preserved decision history

Keeping both changes explains why the project first used H2/JPA and why it later moved to JSON. A single updated design document would have lost this sequence and its rationale.

## OpenSpec: weaknesses and friction observed

### 1. Command discoverability caused initial confusion

The `/opsx:propose` command was first entered in the terminal and was not recognized. OpenSpec has both a CLI and agent/chat commands; users need to understand where each command belongs. Reading the generated skills and using CLI instructions manually resolved the issue.

### 2. Quality depends on the reviewer

The first proposal left several details ambiguous: admin ordering, the concrete API error shape, exact format validation, and synthetic-data constraints. OpenSpec provided the structure, but a deliberate review pass was still required to improve the content.

### 3. Lightweight structure can allow premature technical choices

The initial design accepted H2/JPA because it was part of the first technology request. For a very small POC, that architecture was more complex than necessary. OpenSpec documented the choice but did not automatically challenge whether the technology itself was proportionate.

### 4. Change lifecycle needs discipline

Completed changes remain active until explicitly archived. Teams need a consistent policy for validation, spec synchronization, archiving, and ownership; otherwise the `changes/` area can accumulate completed work.

### 5. No automatic guarantee of business completeness

Strict validation confirms artifact structure and requirement formatting, not that every business concern is correct. Human review, tests, and runtime smoke testing remained necessary.

## Spec Kit: expected strengths

### 1. Strong governance through a constitution

Spec Kit can establish non-negotiable principles in `constitution.md`. This is valuable when every feature must follow security, testing, architecture, compliance, or documentation rules.

### 2. Explicit clarification stage

`/speckit.clarify` is designed to expose underspecified requirements before technical planning. This could have identified the POC's ordering and error-contract gaps earlier.

### 3. Rich quality controls

Spec Kit provides dedicated checklist and analysis stages. `/speckit.checklist` assesses requirement quality, while `/speckit.analyze` checks consistency and coverage across the specification, plan, and tasks before implementation.

### 4. Predictable delivery process

Its default phases give teams a repeatable path from intent to implementation. This is useful when multiple developers, reviewers, or agents need consistent hand-offs.

### 5. Better fit for formal or large initiatives

Detailed plans, data models, contracts, research artifacts, governance principles, and analysis gates are useful when the cost of ambiguity is high.

## Spec Kit: expected weaknesses for this POC

### 1. More process than the POC needs

A constitution, specification, clarification, plan, checklists, tasks, analysis, and implementation workflow would produce more artifacts and review steps than necessary for this small application.

### 2. Slower iteration for rapidly changing requirements

The client changed the persistence architecture after the initial implementation. A phase-heavy process may require revisiting and regenerating several downstream artifacts. That control is useful in high-risk work but can slow a low-risk POC.

### 3. Higher learning and setup cost

Users must understand the Specify CLI, agent commands, templates, phase ownership, and artifact dependencies. Teams benefit from this investment only if they need the stronger process repeatedly.

### 4. Risk of documentation volume without proportional value

Rich templates can encourage exhaustive documents even when a concise decision and a few acceptance scenarios would be sufficient.

### 5. Formal workflow does not replace engineering judgment

Constitution, clarification, and analysis improve consistency, but they still cannot guarantee that the selected architecture is proportionate or that runtime behavior is correct.

## When to use OpenSpec

Choose OpenSpec when most of these are true:

- The work is a POC, prototype, bug fix, refactor, or small-to-medium feature.
- Requirements are expected to evolve during implementation.
- The codebase already exists and changes must be scoped cleanly.
- The team wants proposal/spec/design/task traceability without many mandatory gates.
- Developers use different AI coding assistants.
- Fast feedback matters more than formal governance.
- A concise Git-reviewable change history is sufficient.

Examples:

- Replacing one persistence implementation.
- Adding a small API capability.
- Incrementally modernizing a legacy service.
- Planning a feature across a few repositories using a shared store.
- Solo or small-team AI-assisted development.

## When to use Spec Kit

Choose Spec Kit when most of these are true:

- The project is large, greenfield, long-lived, or shared by several teams.
- Security, compliance, architecture, or test principles must govern every feature.
- Formal clarification and approval gates are required.
- Cross-artifact consistency and coverage analysis are important.
- The team benefits from detailed standard templates and repeatable workflow automation.
- Requirements are stable enough to justify deeper up-front planning.
- Auditability and standardized hand-offs matter more than minimizing process overhead.

Examples:

- Regulated financial or healthcare systems.
- Enterprise platforms with mandatory architecture principles.
- Large product initiatives involving multiple domains and teams.
- Projects requiring formal security and quality checklists.
- Programs where feature plans are routinely converted into tracked delivery work.

## Decision matrix

| Situation | Recommended tool | Reason |
|---|---|---|
| One-week POC | OpenSpec | Faster setup and sufficient traceability |
| Small brownfield refactor | OpenSpec | Change-oriented and easy to iterate |
| Requirements likely to change | OpenSpec | Fluid artifact updates and scoped change history |
| Solo developer or small team | OpenSpec | Lower ceremony |
| Large greenfield platform | Spec Kit | Strong foundation and structured planning |
| Regulated/high-risk system | Spec Kit | Constitution, checklists, and analysis gates |
| Multiple formal review stages | Spec Kit | Explicit phase and quality controls |
| Strict organization-wide standards | Spec Kit | Constitution and customizable presets |
| Team unsure of scope but needs speed | OpenSpec first | Explore/propose can clarify without committing to a full process |
| Team needs maximum repeatability | Spec Kit | More prescriptive workflow and automation |

## Recommendation for the client

For simple POCs and iterative application changes, adopt **OpenSpec as the default**. It delivered the KYC POC with clear requirements, acceptance scenarios, design rationale, implementation tracking, strict validation, and an auditable architecture refactor without excessive ceremony.

Adopt **Spec Kit selectively** when a project requires stronger governance than this POC: organization-wide principles, formal clarification, quality checklists, cross-artifact analysis, or repeatable multi-stage reviews.

A practical organizational policy would be:

1. Start low-risk work with OpenSpec.
2. Escalate to Spec Kit when risk, team count, regulatory requirements, or review complexity justify the additional process.
3. Do not run both frameworks on the same feature unless performing a deliberate evaluation; duplicate sources of truth create more confusion than value.

## Final conclusion

Both tools improve AI-assisted development by moving requirements out of transient chat and into reviewable artifacts. They differ mainly in the amount of governance they provide by default.

- **OpenSpec optimizes for agility with discipline.**
- **Spec Kit optimizes for governance with depth.**

For this KYC POC, OpenSpec achieved the better balance.

## Official references

- OpenSpec repository and overview: https://github.com/Fission-AI/OpenSpec
- OpenSpec documentation: https://github.com/Fission-AI/OpenSpec/blob/main/docs/README.md
- GitHub Spec Kit documentation: https://github.github.io/spec-kit/
- GitHub Spec Kit repository and commands: https://github.com/github/spec-kit
- Spec Kit agentic SDD workflow: https://github.github.io/spec-kit/reference/agentic-sdd.html
- Spec Kit workflow automation: https://github.github.io/spec-kit/reference/workflows.html

Documentation was reviewed on 1 August 2026. Tool capabilities and command names can change, so the official sources should be rechecked before organization-wide adoption.
