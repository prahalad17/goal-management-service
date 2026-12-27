# Goal Management System

Goal Management System V1 is an independently deployable Spring Boot microservice for user owned Goals and their independent Plans, Plan specific sub-goal memberships, Phases, and Actions.

## Run locally

The service uses Java 25, Spring Boot 4, PostgreSQL, and Flyway. Copy `.env.example` to `.env`, then start the database and service:

```powershell
docker compose up --build
```

The local profile supplies a development owner ID (`local-development-user` by default); set `LOCAL_USER_ID` to change it. Production requires PostgreSQL connection settings and a valid OIDC issuer and audience. The service validates JWTs with the existing resource server and takes the owner ID from the token subject.

For a local Maven run, start PostgreSQL with Compose and run `./mvnw spring-boot:run -Dspring-boot.run.profiles=local` (Windows: `./mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local`). Flyway applies the schema migration on startup. Hibernate validates the mapped schema and does not create production tables.

## API

All domain endpoints are under `/api/v1`. Collection endpoints are paginated with `page` (default 0) and `size` (default 20, maximum 100). OpenAPI is available at `/swagger-ui.html`.

| Resource | Endpoints |
|---|---|
| Goals | `POST/GET /goals`, `GET/PUT/DELETE /goals/{goalId}`, `PATCH /goals/{goalId}/status` |
| Plans | `POST/GET /goals/{goalId}/plans`, `GET/PUT/DELETE /plans/{planId}`, `PATCH /plans/{planId}/status`, `POST /goals/{goalId}/plans/{planId}/activate` |
| Memberships | `POST/GET /plans/{planId}/memberships`, `GET/PUT/DELETE /memberships/{membershipId}` |
| Phases | `POST/GET /plans/{planId}/phases`, `GET/PUT/DELETE /phases/{phaseId}` |
| Actions | `POST/GET /plans/{planId}/actions`, `GET/PUT/DELETE /actions/{actionId}`, `PATCH /actions/{actionId}/status` |

Goal status remains user controlled. Plan activation/replacement is transactional, Plan history is independent, and completed Actions or sub-goals do not update Goal or Plan status.

## Validation

Run `./mvnw --batch-mode verify` (Windows: `./mvnw.cmd --batch-mode verify`). The test suite uses H2 for API and domain flows and PostgreSQL Testcontainers for database-specific integration checks when Docker is available.
