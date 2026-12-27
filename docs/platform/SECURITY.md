# Security

The API is stateless and uses OAuth2 Resource Server JWT bearer authentication. CSRF is disabled because the template uses bearer headers, never ambient cookies or sessions; re-enable/review it if that assumption changes. CORS allows only configured origins and does not allow credentials. HTTP business routes require authentication when an issuer is configured. With no issuer, anonymous access is permitted only under `local` and `test`; other profiles fail closed.

Configure `OAUTH2_ISSUER_URI`, `OAUTH2_AUDIENCES`, and optionally `OAUTH2_JWK_SET_URI`. The validator checks standard timestamp claims, exact issuer, signature, and at least one accepted audience. Do not log tokens, Authorization headers, passwords, secrets, or sensitive request bodies. Production secrets come from the deployment secret provider, not YAML or `.env`.

Security headers use Spring Security defaults. Only health/info/docs are public by current route policy; review Swagger and actuator exposure for each deployment. The error entry point emits `application/problem+json` with a safe code and preserves a Bearer challenge.
