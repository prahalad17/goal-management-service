# Docker and deployment

The Dockerfile builds the exact versioned JAR in a Maven/JDK 25 builder and copies it into a JRE 25 runtime. The process runs as UID/GID 10001. Compose is for local development only: PostgreSQL 17, a local volume, and a loopback-bound DB port. The app container is read-only with `/tmp` as tmpfs. No secrets are baked into the image.

Configure deployment environment and injected secrets, run Flyway migrations in a coordinated release step, and use `/actuator/health/readiness` for traffic and `/actuator/health/liveness` for restarts. Configure resource requests/limits and graceful termination budget in the deployment platform. Validate the image against the actual registry, runtime policy, database, Keycloak, and monitoring backend before release; Compose is not a production deployment manifest.
