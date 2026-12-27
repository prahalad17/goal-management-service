# Database standards

PostgreSQL is the only configured service database. Production uses Flyway SQL migrations under `src/main/resources/db/migration` named `V<integer>__<snake_case_description>.sql`. Migrations are append-only; deploy backward-compatible expand/migrate/contract changes and do not edit a migration after it has reached a shared environment. Hibernate uses `ddl-auto=validate`; it must not create or mutate production schema. Run migrations in the deployment startup/release process using the application's configured Flyway credentials, with deployment ordering coordinated for rolling upgrades.

`BaseEntity` supplies UUID ID, `Instant` creation/update timestamps, actor metadata, and `@Version` optimistic locking. It does not impose status, soft delete, or remarks. Unauthenticated/background writes are attributed to `system`; authenticated writes use JWT `sub`. Define transaction boundaries in application services. Keep associations lazy by default, use fetch joins/entity graphs or projections to prevent N+1 queries, and add indexes/unique constraints based on query and domain invariants. Avoid serializing entities directly; map to API DTOs.

No base migration is present because the template has no domain entities. The local/test scaffold uses no speculative tables. Historical immutable audit and lifecycle history are separate service-owned requirements.
