# MS Base

A small Spring Boot 4 / Java 25 starting point for REST microservices. It provides common service infrastructure; add each application's domain model, migrations, endpoints, and business rules in the service built from this repository.

## Included

- Spring MVC, Bean Validation, Spring Data JPA, and configurable MySQL/H2 drivers
- Stateless Spring Security resource-server support for JWTs from an external OIDC provider (for example Keycloak). This service does not issue tokens, register users, or store credentials.
- JPA auditing (`createdAt`, `updatedAt`, `createdBy`, `updatedBy`) with external JWT subject IDs
- Shared API/page response types, pageable and JPA specification helpers, and centralized API errors
- OpenAPI UI and Actuator health/info endpoints
- Local, dev, and test profiles; Docker runtime image and MySQL Compose setup

## Start locally

1. Copy `.env.example` to `.env` and configure the database values. Docker Compose reads `.env` automatically. Start a compatible MySQL instance, or use `docker compose up -d mysql`.
2. Start the app with `bash scripts/run-local.sh` (Windows PowerShell: `./scripts/run-local.ps1`). These scripts load `.env` and select the `local` profile. The application itself defaults to `prod`, which requires explicit database settings and OIDC configuration instead of silently starting open.
3. Open `http://localhost:8080/swagger-ui.html` or `http://localhost:8080/actuator/health`.

To use an in-memory database for development, set `SPRING_DATASOURCE_URL=jdbc:h2:mem:app;MODE=MySQL;DB_CLOSE_DELAY=-1`, `SPRING_DATASOURCE_USERNAME=sa`, and `SPRING_DATASOURCE_DRIVER_CLASS_NAME=org.h2.Driver` in the environment. Spring Boot environment-variable overrides take precedence over profile configuration.

## External authentication

Set `OAUTH2_ISSUER_URI` to the exact issuer URL in tokens from your OIDC provider (for Keycloak, commonly `https://host/realms/{realm}`). When set, the service validates bearer JWT signatures and issuer using the provider's OIDC metadata/JWKS, and requires authentication for all routes except health, Swagger, OpenAPI docs, and `/error`. Keep authorization decisions (roles/scopes/ownership) in each service; validating a token alone does not grant domain permissions.

When the issuer is empty, routes are permitted without authentication only under the `local` and `test` profiles to support a fresh scaffold. Startup fails under other profiles until an issuer and at least one accepted audience are configured. Set comma-separated token audiences with `OAUTH2_AUDIENCES`; tokens must contain at least one matching `aud` claim. Configure comma-separated browser origins with `CORS_ALLOWED_ORIGINS`; credentials are disabled by default. Keep origins explicit.

Auditing stores the JWT `sub` claim as a string, so it supports opaque identity-provider subject IDs. Requests without an authenticated principal leave the audit actor empty. If an application needs a different claim, customize `AuditorAwareImpl` there.

Each HTTP request receives an `X-Request-Id` response header. A safe incoming value is reused; missing or malformed values are replaced with a generated ID. The ID is included in application logs and API error envelopes, so it can be used to correlate a client report with server logs.

## Database and profiles

`APP_PROFILE` defaults to `prod`; select `local` explicitly for a fresh scaffold. `dev` uses the same environment-driven MySQL connection settings. Profiles use `DB_DDL_AUTO=validate` by default and avoid logging SQL or bind values. Flyway is included for versioned migrations. Add SQL migrations under `src/main/resources/db/migration` (for example `V1__create_customer.sql`) before adding corresponding entities, and keep Hibernate schema mutation disabled outside disposable test databases. Tests use H2 with create/drop.

## Docker Compose

Build the jar first, then run:

```bash
bash ./mvnw -DskipTests package
docker compose up --build
```

Compose starts MySQL and waits for its health check before starting the service. It uses the database name and credentials in `.env`; the example credentials are for local development only. For a direct Maven launch, `.env` points at `localhost` and the same credentials, so the Compose MySQL container can serve both workflows.

The application image runs as an unprivileged user and exposes an actuator-backed container health check. The production profile is the default; configure `DB_HOST`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `OAUTH2_ISSUER_URI`, and `OAUTH2_AUDIENCES` in deployed environments.

Graceful shutdown allows up to 20 seconds for in-flight requests to finish. Spring Boot health probes are enabled at `/actuator/health/liveness` and `/actuator/health/readiness`; use readiness for traffic routing and liveness for restart decisions. Only health and info actuator endpoints are exposed over HTTP.

## Make this your service

Update the Maven `groupId`/`artifactId`, Spring application name, Java package (`com.base`), OpenAPI metadata, and Docker/Compose names. Add domain entities and repositories, versioned database migrations, controllers, DTOs, and service-layer logic. Pass endpoint-specific allowlists to `SpecificationBuilderUtil.build` and `PageableBuilderUtil.build`; paging is capped at 100 rows. Supported filters are `EQUALS`, `NOT_EQUALS`, `GREATER_THAN`, `LESS_THAN`, `LIKE`, `IN` (non-empty array), and `BETWEEN` (two comparable values). Values must match the Java type of each allowlisted entity field; parse date/time values in the consuming service before building the specification. Add service-specific authorization rules and audiences before deployment. GitHub Actions runs the Maven verification lifecycle on pushes and pull requests and checks pull requests for newly introduced vulnerable dependencies; Dependabot checks Maven, Docker, and Actions dependencies weekly. Production startup requires explicit database settings plus an issuer and at least one non-empty audience; missing OIDC settings produce an immediate startup error.

### Java package layout

The `com.base` package is organized by responsibility. Keep application-specific code in the matching package as you add features:

| Package | Contents |
| --- | --- |
| `config` | Spring and infrastructure configuration |
| `controller` | REST controllers and HTTP request/response orchestration |
| `dto.request`, `dto.response` | Application-specific request and response DTOs |
| `entity` | JPA entities and persistence base types |
| `enums` | Shared and domain enum types |
| `exception` | Domain exceptions and API error handling |
| `mapper` | DTO/entity mapping components |
| `repository` | Spring Data repositories and persistence queries |
| `scheduler` | Scheduled/background jobs |
| `service` | Service contracts and business operations |
| `service.impl` | Service contract implementations |
| `common.dto`, `common.search` | Cross-feature API DTOs and search primitives |
| `security` | Authentication integration and request security helpers |
| `util` | Stateless reusable utility classes |

Keep controllers thin: validate and translate HTTP input, delegate business operations to a service, and return a response DTO. Put business rules in a service interface and its `service.impl` implementation; repositories should handle persistence only. Add feature-specific subpackages when a service grows (for example `controller.customer` and `service.impl.customer`) while retaining these responsibility boundaries. Empty package placeholders are checked in so the layout is present in every clone.
