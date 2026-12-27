# MS Base Repository Audit

**Scope:** read-only audit of the repository as inspected on 2026-12-25. No application source, dependency, configuration, Docker, or test files were changed. The only workspace edits for this audit are this report and `docs/MS_BASE_IMPROVEMENT_PLAN.md`.

**Evidence note:** Findings below are based on checked-in source/configuration and test files. Tests and builds were not run. A pre-existing working-tree change was present in `mvnw.cmd` (`git status --short` reported `M mvnw.cmd`); it was left untouched and is not attributed to this audit.

## 1. Executive summary

MS Base is a compact Spring Boot service scaffold with good foundations: a stateless OAuth2 resource-server configuration, issuer and audience validation, JPA metadata auditing, allowlisted pageable/filter helpers, centralized MVC exception handling, request IDs, local/test profiles, Docker Compose for MySQL, Actuator probes, CI verification, Dependabot, and focused unit tests.

It is not yet a complete production-ready reusable baseline. The most significant risks are:

1. **Security error handling and authorization are incomplete.** OAuth2 authentication/authorization failures are handled by Spring Security outside `@RestControllerAdvice`, so they do not follow the API error envelope. There are no service-level role/scope policies or user-owned resource enforcement examples (appropriate to leave service-specific, but required before an actual service ships). Keycloak role claim conversion is not configured.
2. **The generic filter utility has unsafe type assumptions.** `SpecificationBuilderUtil` accepts a field allowlist but does not validate field type/operator compatibility or value types; wildcard input is passed through to SQL LIKE semantics, and comparisons can fail at runtime. The DTO does not bound filter count or value size.
3. **Persistence conventions are underspecified.** `BaseEntity` has metadata audit fields and active/inactive status, but no optimistic locking, no soft-delete semantics, and no historical/business event trail. `IDENTITY` couples ID strategy to database behavior and complicates portability/batching. The test database uses schema create/drop while production expects Flyway-managed schema; no migrations currently exist.
4. **API error and response standards are inconsistent.** There are duplicate not-found exceptions, an unused `ApiErrorResponse`, and heterogeneous error paths. Errors have no stable machine-readable code; timestamps use local time; validation reports only the first field error. There is no actual controller/API behavior to assess.
5. **The audit surface is thin.** Tests cover helper happy paths and small slices of security/configuration, but do not exercise real HTTP security, authorization, validation binding, persistence auditing, repositories, database migrations, CORS, or container startup.

No critical exploitable defect was demonstrated from the present scaffold alone. **High** items should be resolved before deriving production services. Whether role mapping, tenant ownership, exact API versioning, soft delete, and a separate history store are required depends on LifeTrack/EMS requirements and is documented as unresolved rather than assumed.

## 2. Existing repository structure

```text
.
├── .github/                 CI and Dependabot
├── scripts/                 local launch scripts
├── src/main/java/com/base/  application, config, common DTOs, entity, exceptions, security, utilities
├── src/main/resources/      profile YAML and Logback configuration
├── src/test/java/com/base/  unit tests and one context-load test
├── src/test/resources/      H2 test profile
├── Dockerfile
├── docker-compose.yml
├── .env.example
├── pom.xml
├── mvnw / mvnw.cmd
└── README.md / HELP.md
```

There are no controllers, application services, repositories, domain entities, migration scripts, API integration tests, or deployment manifests beyond the local Compose setup. This is consistent with a starter scaffold and means endpoint behavior, business authorization, data ownership, relationship conventions, and transaction boundaries cannot yet be verified.

## 3. Existing capabilities and findings

Each finding includes the implementation, limitation, recommended action, priority, and whether it is mandatory. Priority is relative to using this repository as a production service foundation.

### 3.1 Project structure, dependencies, and configuration

| ID | File path | Existing implementation | Issue / limitation | Recommended improvement | Priority | Mandatory? |
|---|---|---|---|---|---|---|
| A-01 | `src/main/java/com/base/**`, `pom.xml`, `application.yml` | Single `com.base` package, separated into `config`, `security`, `entity`, `exception`, `util`, and `common.dto`. | `com.base` and artifact/name `base` are template identities, not service-specific. Generic cross-cutting code and sample application bootstrapping are in one deployable module; no module boundary or service customization contract is documented. | Retain the simple package layout for a single service. Before cloning for EMS, rename group/artifact/application/package and put reusable platform conventions in clearly owned packages. Avoid extracting a shared library until more than one service needs a stable contract. | Medium | Mandatory before service fork |
| A-02 | `src/main/java/com/base/BackendApplication.java` | Standard Boot entry point and component scan root. | No package-level architecture boundaries or explicit scan policy; currently harmless due to small scaffold. | Keep; set the service-specific root package. Add architecture tests only if package rules become nontrivial. | Low | Optional |
| A-03 | `pom.xml` | Boot parent `4.2.1`, Java release 25, Spring MVC/JPA/security/resource server/validation/Actuator, MySQL, Flyway, H2, MapStruct, Lombok, springdoc. | Version compatibility and support window are not recorded. H2 is runtime-scoped in the main artifact, so it may be shipped in production. MapStruct is declared although no mapper exists; Lombok is optional. No Maven Enforcer/toolchain policy or dependency convergence policy. | Verify versions against supported runtime and organizational standards; pin Java via CI/toolchain. Move H2 to test scope unless runtime H2 is an intended feature. Keep MapStruct/Lombok only if service convention uses them. Record upgrade policy and use automated dependency review/SBOM as appropriate. | High | Runtime/version check mandatory; others optional |
| A-04 | `src/main/resources/application*.yml` | Common profile-driven configuration, environment overrides, no SQL/bind logging, `open-in-view: false`, Hibernate schema validation by default. | Local and dev datasource settings duplicate each other. Missing prod variables fail through placeholder resolution, but there is no explicit configuration validation with a clear aggregate message. `DB_DDL_AUTO` can override schema policy in all profiles, including production. | Consolidate shared datasource/JPA settings where safe; validate required prod properties at startup and constrain production DDL policy to `validate`/`none`. Keep secrets external and profile-specific behavior explicit. | High | Mandatory for production deployment |
| A-05 | `README.md`, `HELP.md` | README documents usage and conventions; HELP is generated starter guidance. | README says CI checks newly introduced vulnerable dependencies and describes production requirements, but the workflow’s dependency-review action checks PR dependency changes and is not a full ongoing vulnerability scan. README’s startup routes and paths should be kept synchronized with actual config. | Align claims with CI behavior; document exact tested Java/Boot versions, profile requirements, migration policy, and service customization checklist. Remove/update generated HELP when adopting template. | Medium | Mandatory before distribution |

### 3.2 Security

| ID | File path | Existing implementation | Issue / limitation | Recommended improvement | Priority | Mandatory? |
|---|---|---|---|---|---|---|
| S-01 | `src/main/java/com/base/config/SecurityConfig.java`, `AudienceValidator.java` | Stateless resource server; issuer discovery/validation via `JwtDecoders.fromIssuerLocation`; default JWT validators plus an audience validator requiring one configured audience match; issuer/audience configuration is mandatory outside `local`/`test`. | No HTTP request test proves bearer authentication, bad signature, expired token, wrong issuer, or wrong audience behavior. Startup contacts issuer metadata/JWKS (availability/network dependency) and no explicit JWKS URI alternative is provided. | Add MockMvc/security integration tests for valid and invalid JWT cases and production-like startup. Decide whether issuer discovery is sufficient or an explicit JWK-set option is needed for the deployment network. | High | Mandatory |
| S-02 | `src/main/java/com/base/config/SecurityConfig.java` | Enables method security and requires authentication for all routes when issuer is configured; docs/OpenAPI/health/error routes are public. | `@EnableMethodSecurity` is only a capability; no roles/scopes policy exists. `anyRequest().authenticated()` proves identity only, not permission. `/actuator/info` is not listed as public in matchers even though exposed. | Define an explicit service authorization policy in each derived service, including actuator access. Keep base defaults deny-by-default and add endpoint/method authorization tests. | High | Mandatory before endpoints ship |
| S-03 | `src/main/java/com/base/config/SecurityConfig.java`, `src/main/java/com/base/security/AuditorAwareImpl.java` | JWT subject is used as audit actor; generic authenticated principal falls back to `authentication.getName()`. | No reusable identity abstraction or claim mapping exists for tenant/user IDs. `getName()` fallback may silently use a provider-specific claim. No ownership checks exist; caller identity must not be treated as proof that a requested record belongs to that caller. | Use an explicit identity provider abstraction with documented claim selection; use authenticated identity in repository/service predicates and enforce ownership on every user-scoped access. Keep ownership rules in service-specific business code. | High | Mandatory for user-owned data |
| S-04 | `src/main/java/com/base/config/SecurityConfig.java`, security tests | No custom CORS/CSRF policy beyond `cors()` and a separate `CorsConfigurationSource`; CSRF disabled under stateless bearer-token assumption. | CORS allows a fixed set of methods/headers but excludes `X-Request-Id`; does not expose the response request ID header to browser clients. No max-age. CSRF disablement is appropriate only while auth is bearer-only and no cookie/session auth is introduced. | Add request-ID header to allowed and exposed headers and define preflight cache policy. Document the bearer-only CSRF assumption and revisit it if cookie authentication is added. Test allowed/denied origins and preflight. | Medium | CORS correction mandatory for browser correlation; CSRF note mandatory |
| S-05 | `src/main/java/com/base/config/SecurityConfig.java`, `GlobalExceptionHandler.java` | MVC exceptions return `ApiResponse`; security chain has default Spring Security entry point/access-denied handling. | 401/403 responses bypass `@RestControllerAdvice` and therefore have a different response shape, no request ID envelope, and potentially default body semantics. | Configure `AuthenticationEntryPoint` and `AccessDeniedHandler` that return the agreed safe error schema and status while retaining `WWW-Authenticate` behavior where required. Add HTTP tests. | High | Mandatory |
| S-06 | `src/main/java/com/base/config/SecurityConfig.java`, `OpenApiConfig.java` | Swagger and API docs are public; OpenAPI declares bearer scheme globally. | OpenAPI currently adds a global bearer requirement, including public endpoints, and the security docs may imply endpoint scopes that are not configured. | Set security requirements at intended API scope and explicitly mark public operations once controllers exist. Document Keycloak realm/client role mapping and scope conventions. | Low | Optional until API exists |
| S-07 | `src/main/java/com/base/config/CorsConfig.java` | Explicit origins, no credentials, standard methods. | Empty configured origin list can silently make browser access unavailable; no validation or environment differentiation. `OPTIONS` is allowed as a method, but browser preflight behavior needs test coverage. | Validate origins and test real preflight behavior; use per-environment explicit origins. Avoid wildcard origins if credentials are later enabled. | Medium | Mandatory for browser-facing deployment |
| S-08 | `src/main/java/com/base/security/RequestIdFilter.java` | Validates inbound ID characters/length, generates UUID otherwise, sets response header, stores MDC, removes in `finally`; servlet auto-registration is disabled and filter is inserted into security chain. | Filter ordering relative to framework error handling and security responses is untested. It trusts any syntactically safe client-supplied ID, which is acceptable for correlation but permits spoofed log correlation. It does not expose header through CORS. | Retain syntax guard and cleanup. Decide whether to always generate a server ID or retain client IDs (or record both); test downstream/error/security paths and CORS visibility. | Medium | Mandatory test; behavior decision |
| S-09 | No file | No user-level data ownership, tenant boundary, or Keycloak role conversion implementation. | A valid token can access every authenticated endpoint unless the consuming service adds authorization. No domain code exists yet to demonstrate enforcement. | Document and implement service-level authorization, tenant scoping, and ownership predicates in each service; never rely on client-provided owner IDs. | High | Mandatory where applicable |

### 3.3 Auditing and persistence

| ID | File path | Existing implementation | Issue / limitation | Recommended improvement | Priority | Mandatory? |
|---|---|---|---|---|---|---|
| P-01 | `src/main/java/com/base/entity/BaseEntity.java`, `JpaAuditingConfig.java`, `AuditorAwareImpl.java` | Spring Data JPA metadata auditing populates `createdAt`, `updatedAt`, `createdBy`, `updatedBy`; timestamps are `Instant`; actor uses JWT `sub`. | These fields show current/last metadata only. They do not preserve prior values or explain business transitions. `@EnableJpaAuditing` has no explicit auditor bean reference, though component discovery likely supplies one. No persistence audit test verifies timestamps and actors. | Keep metadata auditing as the lightweight default. Add persistence integration tests; explicitly wire `AuditorAware` if multiple candidates/customization are expected. | High | Mandatory |
| P-02 | `src/main/java/com/base/entity/BaseEntity.java`, no history package | `BaseEntity` changes state and metadata but records no historical snapshots. | Historical audit trail (who changed what, when, and old/new values) is absent. Entity callbacks alone are not a reliable or complete immutable event history, especially for bulk updates. | Add history only if compliance/diagnostic requirements call for it: a narrow append-only audit record/event with actor, action, entity key, time, correlation ID, and carefully selected before/after data. Define retention and sensitive-data policy. | Medium | Optional pending requirements |
| P-03 | `src/main/java/com/base/entity/BaseEntity.java`, `RecordStatus.java` | Shared `Long` primary key with `GenerationType.IDENTITY`; `ACTIVE/INACTIVE`; timestamps, actor fields, remarks. | No `@Version`; concurrent updates can overwrite each other. `IDENTITY` is less portable and can limit insert batching. `status` is not soft delete (rows remain queryable), and no repository filter prevents inactive rows from appearing. `remarks` has no size/meaning convention. | Add optimistic versioning as the standard for mutable entities. Decide service-specific ID strategy (identity is acceptable for MySQL when understood). Name/document inactive vs deleted semantics; provide explicit query conventions if soft delete is required. Bound remarks. | High | Version mandatory for mutable records; status policy mandatory |
| P-04 | `src/main/resources/application*.yml`, `pom.xml`, no `db/migration` | Flyway core and MySQL module included; Hibernate defaults to validation; test profile uses H2 create-drop. | No baseline migration or migration directory. Migration startup behavior and schema ownership are not tested. If production starts with an empty schema and validate, it will fail until service migrations are added. H2 compatibility is not proof of MySQL migration compatibility. | Require versioned Flyway migrations before entity deployment; test migrations against the production database engine (prefer disposable MySQL/Testcontainers if adopted). Keep Hibernate validation and test schema lifecycle intentionally distinct. | High | Mandatory before first persistent service |
| P-05 | `src/main/java/com/base/entity/BaseEntity.java`, profile YAML | `open-in-view: false`, no SQL logging in production, standard JPA transaction infrastructure from Boot. | No explicit transaction conventions or repository/relationship standards exist yet. No service/repository code is available to inspect transaction boundaries, lazy loading, N+1 behavior, or indexes. | Define service-layer transaction boundaries (`readOnly` for queries), DTO mapping inside transaction, relationship ownership/fetch conventions, and index/unique constraints in migrations. Review per domain rather than adding generic defaults. | Medium | Mandatory as domains are added |
| P-06 | `src/test/resources/application-test.yml` | H2 in MySQL mode, create-drop, H2 dialect, no production issuer for test profile. | H2 MySQL mode has behavioral gaps versus MySQL; no migration or persistence integration tests are present. `DB_CLOSE_ON_EXIT=FALSE` is test-specific and reasonable. | Keep fast H2 unit/integration tests, add a small production-dialect migration/repository test path when database behavior matters. | Medium | Mandatory before production data model |

**Auditing distinction and recommended reusable design:**

- **Entity metadata auditing:** already implemented by Spring Data (`createdAt`, `updatedAt`, `createdBy`, `updatedBy`). Retain it and test it.
- **Historical audit trail:** not implemented. Add only when audit/compliance requirements need immutable change records; avoid turning every base entity into a generic event-sourcing system.
- **Business lifecycle history:** not implemented and should be modeled by the consuming service when transitions have business meaning (for example, execution state changes). Keep domain-specific transition records/events separate from generic metadata fields.

### 3.4 API standards and exception handling

| ID | File path | Existing implementation | Issue / limitation | Recommended improvement | Priority | Mandatory? |
|---|---|---|---|---|---|---|
| API-01 | `src/main/java/com/base/common/dto/response/ApiResponse.java`, `PageResponse.java` | Generic success envelope with message/data/time/request ID; page wrapper exposes content, page, size, total count/pages, last. | No controllers establish whether wrapping success responses is consistent or desirable. `LocalDateTime.now()` has no timezone; timestamp construction is inconsistent for the all-args constructor. Page wrapper omits sort and has no links; response metadata can be redundant with standard Spring paging. | Decide a documented response contract. Use UTC `Instant`/offset time and a single factory path if envelope is retained. Make pagination metadata stable and include only useful fields. | Medium | Mandatory contract decision |
| API-02 | `src/main/java/com/base/common/dto/request/SearchRequestDto.java`, `FilterCriteria.java`, `SortCriteria.java` | Paging defaults and validation annotations; sort direction enum; filter operators enum; helper defaults null collections. | No `@Valid` usage can be confirmed because there are no controllers. `FilterCriteria` has no field/operator/value validation; `Object` values are weakly typed. Null page/size silently default, while validation annotations permit null. Filter/sort count and string length are unbounded. | Add nested validation and explicit bounds. Consider typed filter DTOs or service-side type parsers. Bound number and size of filters/sorts and define null behavior. Ensure endpoint applies `@Valid`. | High | Mandatory before exposing search API |
| API-03 | `src/main/java/com/base/util/PageableBuilderUtil.java` | Enforces non-null request/allowlist, page >= 0, size 1..100, allowlisted sort fields. | A null sort direction defaults via getter; duplicate sort fields are accepted; a very large page number may cause costly offset scans. No stable default sort, so page membership can drift when ordering is unspecified. | Retain allowlist and page cap; define max offset or cursor strategy for large datasets; add stable default ordering and duplicate handling where required. | Medium | Mandatory for public paging |
| API-04 | `src/main/java/com/base/util/SpecificationBuilderUtil.java` | Supports equality, inequality, comparisons, LIKE, IN, BETWEEN against allowlisted root fields. | Allowlists only restrict field names, not operation compatibility or value type. Criteria path/value type mismatch may fail in SQL/runtime. LIKE treats `%` and `_` as wildcards and lowercases input using default locale; this can alter semantics and enable broad scans. No null filtering, nested-path policy, maximum list size, range ordering, or filter count. `path.as(Comparable.class)` is unchecked and may not be portable. | Replace untyped operation dispatch with field metadata/type-aware conversion and per-field operator allowlists. Escape LIKE metacharacters (or document wildcard support), use `Locale.ROOT`, cap IN/filter inputs, validate BETWEEN ordering, and test against real JPA. | High | Mandatory before use with untrusted requests |
| API-05 | `src/main/java/com/base/config/OpenApiConfig.java`, `application.yml` | springdoc UI and OpenAPI metadata/security scheme. | Metadata is hard-coded to “MS Base”; no API versioning strategy or endpoint docs exist. Global bearer requirement may misrepresent public routes. | Parameterize service metadata and establish URI/header versioning only if product/API compatibility requires it; document versioning policy and schema. | Low | Optional until API is published |
| E-01 | `src/main/java/com/base/exception/GlobalExceptionHandler.java`, exception classes | Handles two not-found types, bad request, illegal argument, business exception as 400, MVC validation as 400, data integrity as 409, generic as 500. | `NotFoundException` and `ResourceNotFoundException` duplicate meaning. `ApiErrorResponse` is unused. No stable machine-readable code; business errors all map to 400; validation returns only first error; no explicit handling for malformed JSON, binding/type mismatch, constraint violations, missing parameters, unsupported media, or method-not-allowed. Security 401/403 is outside MVC handler. Catch-all can convert framework exceptions into 500. | Consolidate exception taxonomy; define error schema with stable code, safe message, field details, UTC timestamp, request ID. Map common MVC exceptions correctly; preserve statuses and avoid exposing internals. Add security handlers separately. | High | Mandatory |
| E-02 | `src/main/java/com/base/exception/GlobalExceptionHandler.java` | Data integrity violations return a generic 409; unexpected exceptions logged with stack trace and generic response. | Database cause is logged with full exception, which can expose SQL/parameters depending on driver/log settings. There is no categorized logging or correlation ID in log event fields beyond MDC pattern. | Log unexpected exceptions at error with request ID and sanitized metadata; avoid logging raw SQL parameters/secrets. Map known constraint names to safe error codes only when reliable. | Medium | Mandatory production logging policy |

**Recommended error shape (decision to ratify):** a consistent object with `success=false`, stable `code`, safe `message`, UTC `timestamp`, `requestId`, and optional `fieldErrors`/details. Keep details absent for unexpected failures. Use HTTP status as the transport truth; do not encode status only in text.

### 3.5 Shared utilities

| ID | File path | Existing implementation | Issue / limitation | Recommended improvement | Priority | Mandatory? |
|---|---|---|---|---|---|---|
| U-01 | `src/main/java/com/base/util/SpecificationBuilderUtil.java` | Allowlisted dynamic JPA predicate builder. | See API-04: unsafe typing/operation scope, unescaped wildcard semantics, unbounded values, and limited tests (only allowlist rejection). | Harden before an endpoint uses it; add operator/type/value boundary tests and repository-backed tests. | High | Mandatory before use |
| U-02 | `src/main/java/com/base/util/PageableBuilderUtil.java` | Allowlisted sorting and bounded page size. | Does not validate null direction explicitly (getter masks it), duplicate sort fields, deterministic default ordering, or excessive offsets. | Define defaults and bounds; test null entries/direction, duplicate fields, max page, and deterministic order. | Medium | Mandatory before public use |
| U-03 | `src/main/java/com/base/util/SanitizerUtil.java` | `clean` only trims surrounding whitespace. | “Sanitizer” name implies security cleansing, but trimming does not prevent SQL injection, XSS, HTML injection, or unsafe logs. No code uses it. | Rename to `trimTo...`/normalizer or document its narrow behavior. Apply context-specific output encoding and parameterized persistence/query APIs where needed. | Medium | Mandatory clarity; optional if unused |
| U-04 | `src/main/java/com/base/util/DomainGuardsUtil.java` | Null/blank string guards and trim normalization. | Throws generic `IllegalArgumentException`, which global handler exposes as a 400. It is generic infrastructure with little domain value; `requireNonEmpty` returns original whitespace rather than normalized value. | Retain only if services share the convention; use explicit domain exception/codes at boundaries and define whether validation normalizes or only checks. Fix naming/return semantics if adopted. | Low | Optional |

### 3.6 Logging and observability

| ID | File path | Existing implementation | Issue / limitation | Recommended improvement | Priority | Mandatory? |
|---|---|---|---|---|---|---|
| O-01 | `src/main/java/com/base/security/RequestIdFilter.java`, `logback-spring.xml` | Request ID in MDC and console pattern; `finally` cleanup. | Plain text logs only; no trace/span propagation. `springProperty` is named `Kage` and unused. No masking policy or structured fields. | Rename/remove unused property; define JSON logging only if the platform collector needs it. Standardize request/trace IDs and explicitly prohibit tokens/passwords/PII in logs. | Medium | Masking policy mandatory; JSON optional |
| O-02 | `src/main/resources/application.yml`, `SecurityConfig.java` | Exposes health/info; health probes enabled; health details only to authorized users; graceful shutdown 20 seconds. | `/actuator/info` is exposed but not explicitly permitted by security matchers. No metrics/prometheus endpoint, tracing, or readiness dependency checks are configured (not necessarily needed). Container health checks hit aggregate health, not specifically liveness/readiness. | Align exposure and authorization. Keep only needed endpoints. Decide whether metrics/tracing are required by the deployment platform; wire probes to liveness/readiness endpoints where container orchestration expects them. | Medium | Mandatory security alignment; metrics optional |
| O-03 | `src/main/java/com/base/exception/GlobalExceptionHandler.java`, `logback-spring.xml` | WARN for expected errors, ERROR for integrity/unexpected; production root WARN and app INFO. | Expected validation/business events may create noisy logs or disclose submitted field values through exception text. No sensitive-field masking or log test. | Sanitize messages and use structured event fields with request ID; do not log credentials/tokens or arbitrary request bodies. Set levels intentionally per error class. | High | Mandatory |

### 3.7 Testing and CI

| ID | File path | Existing implementation | Issue / limitation | Recommended improvement | Priority | Mandatory? |
|---|---|---|---|---|---|---|
| T-01 | `src/test/java/com/base/**` | Tests cover response request ID, audience parser/validator, filter ID cleanup, auditor identity basics, exception mappings, pageable guardrails, allowlist rejection, and application context. | No coverage threshold or test report policy; no Controller/MockMvc security integration, repository/JPA auditing, migration, CORS, actual JSON error binding, concurrency/version, or container tests. Utility tests are narrow. | Add focused tests by risk in the plan; prefer behavior tests over broad line coverage targets. Include Spring Security test support if needed. | High | Mandatory before production template approval |
| T-02 | `src/test/resources/application-test.yml`, `pom.xml` | H2 test profile; Maven `verify` in CI. | CI verifies Maven lifecycle but does not test MySQL migrations, Docker build/start, coverage, static analysis, or container vulnerabilities. | Add database integration job with MySQL/Testcontainers if chosen; add image build/scan and static checks according to release policy. | Medium | Migration/integration verification mandatory; other checks policy-driven |
| T-03 | `.github/workflows/ci.yml`, `.github/dependabot.yml` | Push/PR Maven verify; dependency review on PR at moderate severity; weekly Maven/Docker/Actions updates. | Dependency review is not a periodic full dependency scan. Actions use major tags and are not pinned to immutable commit SHAs. No permissions for publishing (good), but no artifact provenance/release flow. | Decide whether to pin actions by SHA per org policy, schedule full dependency scanning, and define release pipeline separately. | Medium | Optional / org policy |

### 3.8 Docker, deployment, and CI/CD

| ID | File path | Existing implementation | Issue / limitation | Recommended improvement | Priority | Mandatory? |
|---|---|---|---|---|---|---|
| D-01 | `Dockerfile` | Temurin 25 JRE, non-root UID/GID 10001, healthcheck, app jar. | Single-stage runtime expects host-built `target/base-*.jar`; wildcard may copy multiple jars or fail if artifact name changes. Installs curl in image. No explicit JVM container memory tuning, image digest pinning, or build provenance. | Make artifact selection deterministic or use multi-stage build; pin base image by digest per policy; use health probe path appropriate to orchestration. Add JVM/container sizing only from runtime policy. | Medium | Deterministic artifact mandatory |
| D-02 | `docker-compose.yml`, `.env.example` | Local MySQL 8, healthcheck dependency, named volume, environment injection, app runs as local profile. | Compose publishes MySQL and app ports to all host interfaces by default; sample DB/root credentials are weak and local-only. Compose has no app health dependency/healthcheck separate from Dockerfile behavior. Local profile with blank issuer intentionally permits unauthenticated routes. | Bind local-only database port to loopback or document exposure; keep sample credentials clearly local; ensure Compose is not reused for deployment. Add Compose app health condition if local startup needs it. | Medium | Mandatory local exposure clarity |
| D-03 | `src/main/resources/application-prod.yml`, `.env.example`, scripts | Environment-based DB/OIDC settings, `.env` ignored, scripts load env for local use. | No secret manager integration (environment variables are a configuration mechanism, not secret storage). PowerShell script treats any existing empty process variable as set; shell loader does not strip quotes/comments like a full dotenv parser. | Use deployment secret injection from approved secret store; document local parser limitations and make script behavior consistent. Never commit `.env`. | High | Secret-manager policy mandatory for deployment |
| D-04 | `Dockerfile`, `application.yml` | Non-root runtime, graceful shutdown configured, actuator probes enabled. | No writable filesystem policy/read-only root support or signal/shutdown integration tests. Healthcheck uses `/actuator/health` aggregate status and curl. | Verify startup/shutdown and health under target orchestrator; use liveness/readiness endpoints where supported. Keep writable paths minimal. | Medium | Mandatory deployment verification |
| D-05 | `.github/workflows/ci.yml` | CI executes `./mvnw verify` on push and PR. | Java 25 availability and action references are assumed; workflow has no cache-independent reproducibility checks, test artifacts, or container build. | Keep Maven verify and add only checks required by the delivery pipeline; ensure workflow’s JDK matches supported deployment runtime. | Medium | Mandatory CI/runtime agreement |

## 4. Missing capabilities summary

- No controllers, application services, repositories, concrete domain model, migrations, or sample API contract. This is intentional for a base and must be added in each service.
- No resource authorization policy, Keycloak realm/client role mapping, ownership/tenant enforcement, or authorization integration tests.
- No consistent Security 401/403 error envelope.
- No typed dynamic filter model or comprehensive request-boundary limits.
- No `@Version`, explicit inactive/soft-delete query conventions, or database-specific migration tests.
- No historical audit trail or business lifecycle history. Metadata auditing only is present.
- No API error codes, full error mapping, API versioning decision, or controller-level validation demonstration.
- No structured logging/trace propagation/masking policy, metrics/tracing, or deployment-specific probe authorization decision.
- No DB migration/repository/controller/security/CORS test coverage or container verification.
- No production secret-manager integration or release/deployment pipeline.

## 5. Recommended target architecture

Keep MS Base as a single deployable Spring Boot service template until multiple services demonstrate a stable need for a separately versioned shared library. Use a clear dependency direction:

```text
api (controllers, request/response DTOs)
  -> application (use cases, transaction boundaries, authorization orchestration)
    -> domain (service-owned entities, rules, lifecycle)
      -> persistence (repositories, specifications, migrations)
platform/common (error contract, request context, security adapter, pagination primitives)
```

`platform/common` should contain only stable cross-service behavior. Domain authorization, resource ownership, lifecycle history, entity relationships, and database migrations stay with the consuming service. Keep configuration at the service root and separate local/test/deployment overlays. Prefer explicit JWT claim mapping and policy over provider-specific assumptions spread across code.

## 6. Proposed package and folder structure

```text
src/main/java/<org>/<service>/
├── <Service>Application.java
├── config/                     # Spring wiring, properties, OpenAPI
├── security/                   # resource-server adapters, identity, error handlers
├── platform/
│   ├── api/                    # shared response/error/paging contracts
│   ├── observability/          # request/trace context, logging support
│   └── persistence/            # metadata base types and auditor adapter
├── <feature>/                  # feature-oriented service-owned packages
│   ├── api/                    # controllers and feature DTOs
│   ├── application/            # use cases and transaction boundaries
│   ├── domain/                 # entities, value objects, domain rules
│   └── persistence/            # repositories and adapters
└── exception/                  # only if not under platform/api
src/main/resources/
├── application.yml
├── application-local.yml
├── application-test.yml
├── application-prod.yml
└── db/migration/               # versioned Flyway SQL
src/test/java/<org>/<service>/
├── unit/
├── integration/
├── api/
└── security/
```

This is a proposal, not a requirement to create every package now. For a small service, feature packages can be simpler; do not add empty folders or infrastructure with no use case.

## 7. Files to retain, modify, and add

### Retain as working foundations

- `src/main/java/com/base/config/AudienceValidator.java` — correct simple audience intersection check.
- `src/main/java/com/base/security/RequestIdFilter.java` — safe characters and `finally` MDC cleanup are good foundations.
- `src/main/java/com/base/security/AuditorAwareImpl.java` and `JpaAuditingConfig.java` — metadata audit foundation; add persistence tests and a clear custom claim seam.
- `src/main/java/com/base/entity/BaseEntity.java` — retain only after deciding version/status/ID conventions; do not replace wholesale.
- `PageResponse.java`, `ApiResponse.java`, and pageable helper — usable if their contract is ratified and refined.
- `pom.xml`, profile YAML, `Dockerfile`, Compose, CI, and scripts — retain the useful shape, with the focused changes listed below.
- Existing test classes — preserve and extend rather than replace.

### Files to modify in implementation phases

- `pom.xml` — runtime/test dependency scopes, version policy, optional dependency decisions, test/security tooling.
- `src/main/java/com/base/config/SecurityConfig.java` — security error handlers, route policy, health/info decisions, potentially configurable issuer/JWKS.
- `src/main/java/com/base/config/CorsConfig.java` — allowed/exposed request ID and validation.
- `src/main/java/com/base/config/OpenApiConfig.java` — service metadata and intended security requirement.
- `src/main/java/com/base/security/AuditorAwareImpl.java` — explicit identity/claim abstraction if needed.
- `src/main/java/com/base/entity/BaseEntity.java` and `RecordStatus.java` — optimistic version and status semantics.
- `src/main/java/com/base/common/dto/request/**`, `response/**`, and `util/**` — validation bounds, typed filtering, pagination/error contract.
- `src/main/java/com/base/exception/**` — de-duplicate exception types, structured codes, framework/security mappings.
- `src/main/resources/application*.yml`, `logback-spring.xml`, `.env.example`, `README.md` — validated properties, observability and documentation alignment.
- `Dockerfile`, `docker-compose.yml`, `.github/workflows/ci.yml`, scripts — reproducibility, deployment checks, local hardening.
- Existing tests — expand across integration boundaries.

### Files to add when implementation is approved

- `docs/MS_BASE_AUDIT_REPORT.md` and `docs/MS_BASE_IMPROVEMENT_PLAN.md` (created by this audit).
- Test classes for resource-server HTTP behavior, security error JSON, CORS/preflight, validation/error binding, persistence metadata auditing, optimistic locking, Flyway migrations, and utility type/limit behavior.
- `src/main/resources/db/migration/` only when a service schema is defined; do not add speculative EMS tables to MS Base.
- A typed API error DTO / error code definitions if that contract is approved.
- Deployment secret and observability integration documentation/config only after target platform requirements are known.

## 8. Dependency recommendations

| Dependency | Recommendation | Reason |
|---|---|---|
| Spring Boot starters | Keep, verify supported Boot/JDK pairing. | They provide the current MVC, JPA, Security, validation, resource-server, and Actuator baseline. |
| MySQL connector + Flyway core/mysql | Keep. | Matches stated MySQL target and versioned schema strategy. Add migrations before persistent service release. |
| H2 | Move to test scope unless runtime H2 is an explicit supported deployment. | Avoid shipping an unused test engine in production artifacts. |
| `springdoc-openapi-starter-webmvc-ui` | Keep if interactive docs are part of service workflow; verify version compatibility with selected Boot line. | Useful API docs, but currently metadata is generic. |
| Lombok | Keep only if the team accepts it and annotation processing is reliably configured. | Current code uses Lombok for DTOs; it is optional and excluded from packaged runtime. |
| MapStruct + processor | Keep only if service DTO mapping uses it; otherwise remove. | No mapper currently exists; no need to carry unused compile-time dependencies. |
| DevTools | Keep optional for local development, ensure excluded from production packaging behavior as expected. | Runtime optional dependency is developer convenience. |
| Test support | Add Spring Security test dependency only if not transitively available and needed; add Testcontainers MySQL for migration/repository parity if chosen. | Missing HTTP security and production-dialect tests are material gaps. |
| Security/observability add-ons | Do not add by default. Add tracing/metrics exporters, JSON logging, or scanning tools only to match deployment platform requirements. | Avoid unnecessary infrastructure, consistent with the request. |

No version update is prescribed by this static audit; verify current supported versions and advisories during the implementation phase rather than guessing an upgrade target.

## 9. Required tests before a service is production-ready

1. **Security HTTP tests:** missing/valid/expired/bad-signature/wrong-issuer/wrong-audience JWT; 401/403 schema and headers; method/role/scope enforcement; actuator access.
2. **Ownership tests:** authenticated user cannot read/update/delete another user’s resource; tenant boundary tests if tenancy exists; prove owner identity comes from token context.
3. **CORS/request ID tests:** allowed and rejected origins, preflight, response header visibility, malformed incoming IDs, and MDC cleanup on exception/security rejection.
4. **Error contract tests:** bean validation with multiple field errors, malformed JSON, enum/type conversion, missing parameter/path resource, business conflict, integrity constraint, and unexpected exception redaction.
5. **Persistence tests:** created/updated timestamps and actor, anonymous/system actor behavior, optimistic lock conflict, status visibility rules, and migration startup.
6. **Utility tests:** all filter operators against repository data, wrong types, unsupported operator/field, LIKE escaping/case behavior, empty/oversized IN, invalid BETWEEN, null and large paging, duplicate sorts, stable ordering.
7. **Controller tests:** status, response envelope, validation and pagination behavior once endpoints exist.
8. **CI/deployment checks:** run Maven verify; test Flyway and repositories on MySQL-compatible engine; build/start container; assert non-root process and probes; dependency/image scanning according to org release policy.

## 10. Risks and unresolved decisions

- Which Keycloak claims contain realm roles, client roles, scopes, stable user ID, and tenant ID? Are role/tenant authorization requirements common across all LifeTrack services?
- Is a universal success envelope required, or should ordinary REST responses use standard resource representations with a consistent error schema only?
- What error code namespace and validation field-error format should clients depend on?
- Should IDs be numeric database IDs, UUID/ULID, or opaque IDs at the API boundary? Is MySQL the only supported database?
- Does `INACTIVE` mean hidden from normal queries, or is a distinct soft-delete state required? What are restore and retention semantics?
- Which records need immutable historical audit, and what data must be redacted/retained? What business lifecycle transitions need their own history?
- Are user-owned or tenant-owned records part of EMS, and what exact authorization policy is expected?
- What deployment platform consumes health probes, secrets, metrics, tracing, and structured logs? Are public Swagger/info endpoints acceptable in production?
- Is Java 25 the intended production runtime and is it supported by deployment images/toolchains?
- Should MySQL migration tests use Testcontainers or a managed ephemeral test service?

## 11. Priority summary

- **Critical:** none identified from this scaffold in isolation.
- **High:** unify 401/403 handling; define endpoint authorization/ownership before endpoints ship; type-safe and bounded dynamic filtering before use with untrusted input; add optimistic locking for mutable records; define and test full error handling; establish migration/test strategy; enforce secret and sensitive-log policy.
- **Medium:** CORS request-ID exposure; deterministic container artifact; profile property validation; persistence and security integration tests; status/soft-delete semantics; logging and actuator alignment; dependency scope/version policy.
- **Low:** package cleanup, OpenAPI metadata refinement, remove unused helpers/dependencies where not adopted, and optional structured logging/metrics based on platform needs.

