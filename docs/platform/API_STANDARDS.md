# API standards

Expose service resources under `/api/v1/...`. Use normal REST status codes and resource representations; do not wrap every success in `ApiResponse`. For breaking changes introduce a new `/api/v2` contract and publish a deprecation window. Validate request DTOs with Jakarta Validation, including nested `@Valid` values. Use `PageResponse` for page results and cap requests at 100 rows; sorting and filter field sets must be endpoint-specific allowlists. The pageable helper caps deep offsets at 1,000,000 and rejects duplicate sort keys.

`SpecificationBuilderUtil` rejects fields outside its caller-provided allowlist, invalid value types, unsupported text operations, excessive filter values, and oversized `IN` lists. JSON numeric values must match the entity field type; normalize DTO filter values before invoking it when the API accepts another representation. LIKE input treats `%`, `_`, and `\\` literally. Keep filter/operator policy narrow per endpoint; never pass client property paths directly to JPA.

SpringDoc is configured with the HTTP Bearer scheme and global authenticated API requirement. Change title/description/version per derived service. Describe DTOs and responses on actual controllers. Errors use the RFC 9457 Problem Details media type and fields plus `code`, `timestamp`, `requestId`, and optional `fieldErrors`.
