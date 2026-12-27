# Technical decisions

- Java 25 and Spring Boot 4.2.1 are retained from the repository baseline; CI and the container use Java 25. Confirm vendor support and patch cadence against the chosen deployment runtime before release.
- PostgreSQL is the single standard database. MySQL configuration was removed; Flyway PostgreSQL support is used.
- API success bodies remain conventional REST representations; errors use RFC 9457-compatible Problem Details plus stable extensions.
- JWT `sub` is canonical identity. Keycloak realm/client roles and standard scopes map to explicit Spring authorities.
- UUID IDs and optimistic locking are shared metadata conventions. Status, soft deletion, remarks, and historical audit are service-specific.
- No API gateway, broker, service registry, distributed config service, or tracing backend is required by this template.
- The repository is a service template, not a separately versioned shared platform library; extract shared code only after cross-service contracts stabilize.
