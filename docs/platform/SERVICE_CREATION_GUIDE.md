# Service creation guide

Use this repository as the starting source for a new independent service. Copy/clone the repository into its own project; do not make EMS/GMS depend on this application's database or deployable artifact. Rename Maven `groupId`, `artifactId`, project name, `spring.application.name`, Java package `com.base`, OpenAPI title/description/version, Docker image/JAR path, Compose service names, and docs. Keep only platform code that the service uses. Put business behavior under service-owned feature packages.

## Configure identity and database

Create a Keycloak confidential/public client appropriate to the Angular/API flow, set the service audience mapper, define that service's own roles, and place roles in realm or `resource_access.<client-id>.roles`. Set `OAUTH2_ISSUER_URI`, `OAUTH2_AUDIENCES`, optional `OAUTH2_JWK_SET_URI`, and `KEYCLOAK_CLIENT_ID`. Add explicit URL, username, and password via `DB_HOST`, `DB_PORT=5432`, `DB_NAME`, `DB_USERNAME`, and `DB_PASSWORD`. Set the Angular origin in `CORS_ALLOWED_ORIGINS`. Production runs as `prod`; do not deploy with the `local` profile.

## Add a domain feature

Follow the responsibility-based package layout in the root README: put REST controllers in `controller`, feature DTOs in `dto.request` and `dto.response`, entities and domain rules in `entity`, service contracts in `service`, implementations in `service.impl`, repositories in `repository`, and mapping code in `mapper`. Add feature subpackages (such as `controller.customer` and `service.impl.customer`) as the service grows. Keep transactions and authorization at the service boundary. Use `/api/v1/...`. Add Flyway SQL to `src/main/resources/db/migration` as `V1__...sql`, then increment versions; never edit released migrations. Use `BaseEntity` where UUID and metadata auditing fit, or define a service-specific entity if they do not. Use DTO mapping and repository projections/fetch plans to prevent N+1 queries.

For user-owned rows, store the owner using the authenticated identity from `CurrentUserProvider`. Query by both resource ID and owner ID in the repository and return the service's chosen not-found/forbidden policy. Never trust an owner ID supplied in a request. Add role/scope checks with method security or explicit service authorization; token authentication alone grants no business permission.

Set service-specific SpringDoc metadata and document secured operations. Add unit tests and PostgreSQL Testcontainers integration tests for migrations, auditing, optimistic locking, query ownership, API validation, and JWT access policy. Run `./mvnw verify`; for local database/app use `docker compose up --build` after copying `.env.example` to `.env`. Build the image in CI, inject deployment secrets externally, coordinate migration execution, and configure readiness/liveness probes. Validate with the target Keycloak, PostgreSQL, container platform, and observability stack before calling the service production ready.
