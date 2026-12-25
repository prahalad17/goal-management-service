# Architecture

MS Base is one independently deployable Spring Boot application template. It contains no domain tables, controllers, or cross-service database access. A service owns its domain, API, transactions, migrations, and database. Shared behavior stays in the existing `config`, `security`, `common`, `exception`, `entity`, and `util` packages until reuse justifies a stable library.

Request flow: servlet request ID filter → stateless Spring Security resource server → versioned service controller → application service (transaction and authorization) → service-owned repository → PostgreSQL. Outbound service calls use documented REST APIs and caller/service credentials; never connect to another service's database. No registry, broker, gateway, or circuit-breaker dependency is included.

The current package root is `com.base`. Derived services rename it and Maven coordinates. Feature code should use `<feature>.api`, `.application`, `.domain`, and `.persistence` where that separation is useful. Do not create empty packages.
