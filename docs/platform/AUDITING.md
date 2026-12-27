# Auditing

`BaseEntity` metadata is populated through Spring Data JPA auditing: `createdAt`, `updatedAt`, `createdBy`, `updatedBy`; times are `Instant`. Authenticated changes use the validated JWT subject. Background/unauthenticated writes use actor `system`; use an explicit service-level mechanism if a job needs a named actor.

Metadata answers who last created/updated the current row. It is not a historical audit trail and does not capture prior values. Add immutable history only where the service has a defined need, access controls, redaction policy, retention period, and migration plan. Business lifecycle history belongs to the owning domain. This is not event sourcing.
