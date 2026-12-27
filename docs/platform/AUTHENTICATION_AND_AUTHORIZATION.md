# Authentication and authorization

Keycloak access tokens are validated as JWTs. `sub` is the canonical user ID. `CurrentUserProvider` exposes the authenticated ID, authentication state, mapped authorities, and validated token attributes so services do not parse JWTs throughout business code. `requireUserId()` fails when no authenticated user exists.

Authorities include standard `scope`/`scp` values as `SCOPE_*`, realm roles as `ROLE_*`, and (when `KEYCLOAK_CLIENT_ID` is set) that client's roles as `ROLE_<client-id>_*`. A service must define its own role/scope policy with request matchers and/or `@PreAuthorize`; authentication is not permission. For user-owned resources, derive owner ID only from `CurrentUserProvider` and enforce it in the application service and repository predicate, for example `findByIdAndOwnerId(id, currentUser.requireUserId())`. Never accept a trusted owner ID from the client. This base has no fake ownership annotation or business endpoint.

Configure Keycloak to issue the expected audience and roles in realm/client access claims. Exact client scopes, role names, and policies are service-specific.
