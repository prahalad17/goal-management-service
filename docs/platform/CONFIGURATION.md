# Configuration

`application.yml` defaults to `prod`. `local` and `dev` use environment-configured PostgreSQL; `test` is configured in test resources. Production requires `DB_HOST`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `OAUTH2_ISSUER_URI`, and at least one `OAUTH2_AUDIENCES` value. `OAUTH2_JWK_SET_URI` is optional when issuer discovery is unavailable. `KEYCLOAK_CLIENT_ID`, `CORS_ALLOWED_ORIGINS`, and `SERVER_PORT` are optional. Production Hibernate schema policy is fixed to validation.

Copy `.env.example` to `.env` for local shell/Compose convenience only. Never commit `.env`, and never use it as production secret storage. Inject production credentials through a secret manager or orchestrator. Local auth may be bypassed only by selecting the explicit `local` profile with issuer unset; never use that profile in deployment.
