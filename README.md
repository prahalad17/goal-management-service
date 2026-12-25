# MS Base

MS Base is a Spring Boot 4 / Java 25 service template for independently deployable LifeTrack services. It provides shared security, identity, persistence metadata, error handling, pagination/filter helpers, OpenAPI, PostgreSQL configuration, and local container setup. It contains no EMS/GMS business logic or schema. Each derived service owns its domain and PostgreSQL database.

## Start locally

Copy `.env.example` to `.env`, then run `docker compose up --build`. Compose starts PostgreSQL 17 and the app with the explicit `local` profile. Local sample credentials are for development only. To run from Maven, start PostgreSQL on localhost and run `./mvnw spring-boot:run` (PowerShell: `./mvnw.cmd spring-boot:run`); scripts in `scripts/` load local `.env` values. Open `http://localhost:8080/swagger-ui.html` and `http://localhost:8080/actuator/health`.

The default profile is `prod`. Production requires `DB_HOST`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `OAUTH2_ISSUER_URI`, and `OAUTH2_AUDIENCES`; schema policy is Hibernate validation. `OAUTH2_JWK_SET_URI` can be set when issuer metadata discovery is not suitable. Inject production secrets through the deployment secret manager. `.env` is only a local convenience file.

## Security and identity

The API is a stateless OAuth2 resource server. Tokens must have a valid signature, exact issuer, valid timestamps, and at least one configured audience. JWT `sub` is the canonical user ID. `CurrentUserProvider` exposes identity and mapped authorities. `KEYCLOAK_CLIENT_ID` enables `resource_access.<client-id>.roles` mapping; realm roles map to `ROLE_*`, client roles to `ROLE_<client-id>_*`, and scopes to `SCOPE_*`. Each service defines its own authorization rules. For user-owned data, derive the owner from the provider and include it in repository predicates; do not trust request-supplied owner IDs.

When the issuer is unset, anonymous requests are allowed only with `local` or `test`; other profiles fail closed. CORS is explicit and credential-free. CSRF is disabled under the bearer-header-only model. Errors, including security 401/403, use `application/problem+json` with stable codes, request ID, safe message, and validation fields where applicable.

## Persistence and APIs

PostgreSQL is the only configured database. Add service migrations at `src/main/resources/db/migration` using `V<number>__description.sql`; do not edit released migrations. Production uses Flyway and Hibernate `validate`. `BaseEntity` supplies UUID ID, UTC `Instant` metadata, system/user actor auditing, and optimistic locking. Status, soft delete, historical audit, and business lifecycle data remain service-specific.

Use `/api/v1/...`, conventional REST success responses, endpoint-specific filter/sort allowlists, and `PageResponse` for pages. Page size is capped at 100 and deep offsets are rejected. Dynamic filtering enforces field allowlists, type checks, limits, and literal LIKE behavior. See `docs/` for the specific contracts.

## Verification and container

Run `./mvnw --batch-mode verify`. CI uses Java 25, Maven caching, `verify`, and dependency review on pull requests. PostgreSQL integration tests use Testcontainers and report skipped when Docker is unavailable. The multi-stage image runs as UID 10001, uses a read-only filesystem in Compose, and has graceful shutdown and health endpoints. Compose is local development only; deployment must supply secrets and configure the target platform's migration and probe policies.

## Create a service

Follow [docs/SERVICE_CREATION_GUIDE.md](docs/SERVICE_CREATION_GUIDE.md) to rename the coordinates/package, configure Keycloak and PostgreSQL, add service-owned migrations and feature packages, enforce resource ownership, add tests, and build/deploy. Review all guides under `docs/`; they describe the implemented base and call out deployment validation still required.
