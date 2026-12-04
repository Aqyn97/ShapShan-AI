# API

## Week 4 additions — 2026-12-04

- GET `/reports/{id}/understanding`: four typed lists `quickUnderstanding`, `documentedContext`, `ideas`, `suitability`, plus `missingInformation`. Units retain evidence ID, original text, kind, source URL/retrieval and review disclosure. Only eligible project-authored contextual units are rendered; old reports remain readable with explicit missing context.
- POST `/reports/{id}/feedback`: JSON `{category}` with the existing guest header/body protections. Categories: INCORRECT_INFORMATION, WRONG_IDENTITY, MISSING_INFORMATION, CONFUSING_EXPLANATION, BROKEN_SOURCE. Returns 202 `{status:"RECEIVED"}`; exact duplicate is idempotent; five new flags/client/hour, 1,000/global/day. Withdrawn/missing report 404; no public read/update/delete feedback routes or free text.
- GET `/demo/reports`: actual reviewed persisted example descriptors, original-source disclosure and report routes, or an honest empty array if no reviewed seed installed. No inference on listing/view/reload.
- Search responses add `retrievedAt` while retaining existing fields; cache hits preserve the retrieval instant. Search TTL 10 minutes, resolved metadata one hour; persisted records are prior snapshots.
- Provider failures add safe `code` while preserving status/problem contracts. HTTP errors, transport categories, PROVIDER_PAUSED, PROVIDER_DISABLED and LOCAL_CAPACITY are distinct. Retry-After must be honored; an outage is not an empty search result.

Production frontend routes are explicit SPA paths; unknown `/api` remains JSON 404, never HTML. Cross-origin guest mutations are rejected; no CORS or authentication is introduced. Refer to earlier contracts below for unchanged bounds.

## Historical Week 1–3 notes

The following sections preserve the earlier milestone design and observations. Current Week 4 contracts above supersede their planned production/pacing statements.

Base `/api/v1`. JSON, UTC ISO-8601 timestamps, UUID canonical IDs. Public guest access. Responses use `Cache-Control: no-store`; provider caching is internal. Enable optional OpenAPI JSON with `OPENAPI_ENABLED=true`, then GET `/v3/api-docs` on Java's loopback port. Swagger UI is not included.

| Method / path | Contract |
| --- | --- |
| GET `/health` | 200 `{"status":"UP"}` when the database answers; failure does not reveal DB details |
| GET `/search?q=…&mode=TITLE&author=…&page=1&size=20` | mode TITLE/AUTHOR/ISBN; author only with TITLE. Query and author max 200; size 1–40, page 1–100. ISBN checksum required. Returns `{results,total,page,size}` |
| POST `/catalog/books/resolve` | JSON `{workId:"OL…W",editionId:"OL…M"}`; edition optional. `Content-Type: application/json`, `X-ShapShan-Guest: 1`, bounded body ≤4096 bytes with Content-Length. 200 `{id}` with Location; repeat selections reuse identity |
| GET `/content/{uuid}` | persisted work, authors and selected editions; 404 when absent |
| GET `/content/{uuid}/sources` | source URL, external/provider IDs, retrieval time, policy and normalized field evidence; 404 when content absent |

Candidates include workId, nullable editionId, title, authors, nullable firstPublishYear, editionCount and publicationDate. Work search does not assign edition-specific ISBNs. ISBN search returns edition title and exact work references; author display can be unavailable until selection. An empty results array differs from provider failure. Provider totals describe its index, not independently verified or deduplicated books.

Canonical details include id, workId, title, nullable firstPublication, retrievedAt, authors and editions. Edition facts include publicationDate, languages (provider three-letter codes), publishers, normalized isbn13 and retrievedAt. Missing values remain null or empty; clients explicitly label them. Source evidence can include JSON null to record an unavailable field, with attribution to the retrieved record.

Errors use Problem Details with status/detail: 400 invalid input, 403 guest mutation protection, 404 absent resource, 405 unsupported method, 409 inconsistent work/edition relationship, 413 excessive/unbounded body, 422 report evidence bounds, 429 application limit, 502 invalid/timed-out upstream, 503 upstream or local capacity pause, 500 unexpected internal failure. 429/503 and provider failures can include Retry-After. Internal exceptions, SQL, stack traces and credentials are not public error content.

Default application bounds: 60 requests/minute per direct IP, 12 in-flight API requests; at most four concurrent admitted provider calls. Do not trust X-Forwarded-For. Limits are single-instance and unsuitable as a complete distributed abuse defense. Test fixture profile uses a higher local request quota for deterministic browser repetition.

## Week 2 endpoints

All existing guest JSON/custom-header, direct-IP, size and CORS controls apply.

- POST /api/v1/research: `{contentId: UUID, enrich: boolean}`; 202 for a new/active job, 200 for a cached report. Returns `{jobId,reportId,state,reused}`. No public provider, model, quota or worker overrides. Work scope, English, schema/validator version 1 and prompt version 3.
- GET /api/v1/research/jobs/{id}: safe state, content ID, timestamps, completed report ID and failure category. Worker identity, leases and internal errors are excluded.
- GET /api/v1/content/{id}/report: current non-withdrawn report or 404.
- GET /api/v1/reports/{id}: immutable report version, generation mode, creation time, limitations and exact source-supported claims.
- GET /api/v1/reports/{id}/sources: snapshot claims with their genuine source URL, retrieval time, category and policy.

States: QUEUED → FETCHING → optional GENERATING → VALIDATING → COMPLETED; failures retry after five seconds, at most three acquisitions, then FAILED. Leases expire after 90 seconds. UI polls every two seconds only while active, pauses after status errors until explicit retry, and aborts on navigation. Reports use /reports/{uuid} shareable routes. New per-client requests are capped at five/hour; pending jobs at 20. Cache/admitted-job reuse precedes new-work limits. Admission uses a persisted salted client hash, not raw IP storage.

## Week 3 additions — 2026-12-02

- GET `/api/v1/music/search?q=...&artist=...&page=1&size=10`: title, artist-only or combined search. Each normalized field ≤200 characters; at least one required; pages 1–100, size 1–20. Both fields are quoted literal Lucene terms with reserved characters escaped. Returns `{contentType:"MUSIC",results,total,page,size}`. Candidates include exact recordingId, title, ordered artistCredits/join phrases, nullable duration/disambiguation and at most two release samples. Search order is not popularity.
- POST `/api/v1/catalog/music/resolve`: `{recordingId:"complete-MBID"}` with existing same-origin JSON/custom-header controls. Returns 200 `{id}` and Location. Full UUID shape is mandatory; URLs/abbreviated UUIDs are rejected. Repeated/concurrent resolution reuses one canonical UUID. Redirected/different identities return 409 rather than silently merging.
- GET `/api/v1/content/{id}` now includes `contentType` BOOK/MUSIC. Existing Book fields remain compatible. MUSIC returns recordingId, durationMs, disambiguation, artistCredits, works/performance qualifiers, sampled releases, explicitly scoped credits, coverage and retrievedAt.
- Existing `/research`, `/research/jobs/{id}`, `/content/{id}/report`, `/reports/{id}` and report sources support both categories. Clients cannot override persisted category, strategy, evidence policy or quota. Reports include `contentType`; historical UUID routes remain unchanged. Book prompt 3 and Music prompt music1 share schema/validator 1.

Music provider admission permits two callers with shared one-second pacing; existing Open Library permits four. Shared API limits remain 12 in-flight requests and 60/direct-IP/minute. Music 503/Retry-After backoff is isolated from book discovery. Empty results, missing fields, malformed upstream data and identity conflicts remain distinct. Frontend routes are `/music/search`, `/music/{canonicalUUID}`, and shared `/reports/{UUID}`.
