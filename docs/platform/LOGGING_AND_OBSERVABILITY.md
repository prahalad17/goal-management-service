# Logging and observability

`X-Request-Id` accepts only 1–64 safe ASCII letters/digits/period/underscore/hyphen; otherwise the server generates a UUID. It is returned to the caller, placed in MDC, and cleared in `finally`. CORS exposes it to Angular. Log patterns include request ID. Never include bearer tokens, Authorization headers, passwords, secrets, or sensitive payloads in logs. Exception logs should be categorized and avoid logging request bodies.

Actuator exposes only `health` and `info`; health liveness/readiness probes are enabled. Health detail is `when_authorized`. Keep management exposure restricted in deployment. The template has no mandatory tracing backend; instrument with the organization's OpenTelemetry/Micrometer exporter in deployment when available and propagate `traceparent` and request/correlation IDs across REST calls. Do not make local startup depend on a collector.
