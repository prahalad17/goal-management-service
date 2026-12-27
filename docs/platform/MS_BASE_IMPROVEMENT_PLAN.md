# MS Base Improvement Plan

This plan follows the audit in [`MS_BASE_AUDIT_REPORT.md`](MS_BASE_AUDIT_REPORT.md). Each phase has a small scope and an independent verification gate. It does not create EMS domain entities or business behavior. No implementation is included in this document.

## Phase 0 — Confirm baseline and decisions

**Scope**

- Record current working-tree state (including the pre-existing `mvnw.cmd` modification) before implementation.
- Agree supported Java/Spring Boot line, database, API envelope, error-code format, security claim mapping, and production actuator policy.
- Decide whether `INACTIVE` is enough or whether soft delete is needed; decide if historical audit is required.

**Verify independently**

- Decisions are written in repository documentation or service standards.
- Baseline `mvnw verify` result and existing tree status are captured without overwriting user changes.

## Phase 1 — Make the HTTP error contract complete

**Scope**

- Consolidate duplicate not-found exception types and remove/repurpose the unused error DTO.
- Define stable error codes, UTC time, request ID, and optional validation field errors.
- Map validation, unreadable JSON, type conversion, missing parameter, missing resource, method/media errors, business errors, integrity conflicts, and unexpected errors to correct statuses.
- Add Security `AuthenticationEntryPoint` and `AccessDeniedHandler` with the same safe schema.

**Verify independently**

- MVC tests assert status, code, schema, and redaction for each exception category.
- Security tests assert 401/403 responses and required authentication headers.

## Phase 2 — Close resource-server and CORS behavior gaps

**Scope**

- Preserve issuer and audience validation; make supported issuer/JWKS configuration explicit.
- Decide Keycloak role/scope claim mapping and provide an identity abstraction for stable subject/tenant claims.
- Align actuator route policy with exposed endpoints.
- Allow and expose `X-Request-Id` in CORS; validate origins and define preflight cache behavior.
- Retain stateless sessions and disabled CSRF only while bearer-only authentication remains the policy.

**Verify independently**

- MockMvc tests cover JWT signature/issuer/audience/expiry and anonymous/authenticated/forbidden requests.
- CORS tests cover allowed and denied origin preflight and browser-visible request ID.
- Method/role/scope tests prove enforcement at intended service boundary.

## Phase 3 — Harden shared search and pagination utilities

**Scope**

- Bound filter/sort counts and values; define null semantics and a stable default sort.
- Add per-field supported operators and runtime value conversion/type checks.
- Define LIKE wildcard/escape behavior using locale-independent case handling.
- Bound `IN`, validate `BETWEEN` endpoint types/order, and handle invalid property paths safely.
- Decide maximum page offset or cursor strategy; reject duplicate sort fields or document precedence.
- Rename/document `SanitizerUtil` as whitespace normalization and clarify `DomainGuardsUtil` semantics.

**Verify independently**

- Unit tests cover each accepted operator and every invalid/oversized case.
- Repository-backed tests prove generated predicates behave as specified on actual JPA data.
- No SQL is executed for rejected allowlist/type cases.

## Phase 4 — Set persistence conventions

**Scope**

- Add optimistic versioning for mutable base entities.
- Decide ID strategy and status/soft-delete query conventions; bound/document `remarks`.
- Keep metadata auditing and explicitly define behavior for user, anonymous, and system writes.
- Define transaction, relationship ownership, fetch, index, uniqueness, and schema migration conventions.
- Keep generic metadata auditing separate from optional historical audit and service-owned lifecycle history.

**Verify independently**

- Persistence tests verify created/updated metadata and actor.
- Concurrency test demonstrates stale update rejection.
- Status query tests demonstrate visibility semantics.
- Flyway migration tests run against a MySQL-compatible database; Hibernate remains validation-only for production.

## Phase 5 — Align configuration and dependencies

**Scope**

- Validate required prod settings with clear startup failures and constrain production DDL policy.
- Deduplicate common profile settings where it improves clarity without changing behavior.
- Move H2 to test scope unless runtime use is confirmed; remove unused MapStruct/other dependencies only after service convention decision.
- Pin/document Java toolchain and supported Boot/springdoc pairing.
- Document secret injection requirements and local `.env` limitations.

**Verify independently**

- Startup tests cover missing and valid production properties.
- Maven dependency tree confirms production artifact does not include test-only H2.
- CI JDK and runtime image use the agreed Java line.

## Phase 6 — Improve logging and operational probes

**Scope**

- Define sensitive-data masking and safe logging rules; preserve request ID MDC cleanup.
- Remove unused Logback property and decide whether structured JSON, trace IDs, and metrics are required by the target platform.
- Align `/actuator/info` and health access rules with endpoint exposure.
- Use liveness/readiness-specific container/orchestrator probes and verify graceful shutdown.

**Verify independently**

- Tests or focused integration checks verify MDC cleanup on normal and exceptional exits.
- Probe checks confirm health/readiness/liveness status and security behavior.
- A log review confirms tokens, passwords, and sensitive payloads are absent.

## Phase 7 — Make container and local development behavior deterministic

**Scope**

- Ensure Docker copies exactly one expected jar or builds it in a multi-stage image.
- Keep the image non-root, minimize writable paths, and decide image digest pinning policy.
- Bind local database publishing to loopback where practical; clearly label local credentials/profile.
- Make PowerShell and Bash `.env` behavior consistent enough for documented supported syntax.
- Keep Compose as local development tooling, not a production deployment definition.

**Verify independently**

- Build and start the image from a clean checkout.
- Inspect runtime UID, listening ports, health status, and graceful stop behavior.
- Verify local Compose starts the service and MySQL with only the documented setup.

## Phase 8 — Expand CI and service readiness checks

**Scope**

- Retain Maven `verify`; add MySQL migration/repository integration job if selected.
- Add container build and scan, scheduled dependency scanning, action SHA pinning, or SBOM/provenance only according to release policy.
- Add required security, auditing, CORS, error, and utility tests from the audit before approving the template.

**Verify independently**

- Fresh pull request runs all required CI jobs to green.
- A deliberately invalid migration/security scenario fails the relevant job.
- The CI report clearly identifies tests and scan results.

## Phase 9 — Prepare the service template for reuse

**Scope**

- Rename artifact, application name, package, OpenAPI metadata, Docker/Compose names, and documentation placeholders when creating a service-specific copy.
- Document the service customization checklist and keep shared platform code limited to stable cross-service behavior.
- Do not add EMS business entities or lifecycle behavior as part of MS Base hardening.

**Verify independently**

- Clean service copy builds and tests under its new coordinates/package.
- No `com.base`, “MS Base”, or sample database identifiers remain unintentionally.
- Security defaults still fail closed outside local/test profiles.

## Suggested sequencing

Phases 0–3 address API and security boundary behavior first. Phases 4–6 establish persistence and runtime policies. Phases 7–8 validate packaging and continuous checks. Phase 9 is applied when a concrete service is derived from the base. Phases may be split into separate pull requests; each phase has an explicit verification gate so its changes can be reviewed independently.

## Approval boundary

This plan is a proposal only. Implementation should begin only after review of the audit and resolution of the open decisions listed in the report, especially Keycloak claim/authorization conventions, API/error contract, ID/database support, status/history requirements, and deployment platform expectations.
