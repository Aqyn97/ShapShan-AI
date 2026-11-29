# API — Week 1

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

Errors use Problem Details with status/detail: 400 invalid input, 403 guest mutation protection, 404 absent resource, 405 unsupported method, 409 inconsistent work/edition relationship, 413 excessive/unbounded body, 429 application limit, 502 invalid/timed-out upstream, 503 upstream or local capacity pause, 500 unexpected internal failure. 429/503 and provider failures can include Retry-After. Internal exceptions, SQL, stack traces and credentials are not public error content.

Default application bounds: 60 requests/minute per direct IP, 12 in-flight API requests; at most four concurrent admitted provider calls. Do not trust X-Forwarded-For. Limits are single-instance and unsuitable as a complete distributed abuse defense. Test fixture profile uses a higher local request quota for deterministic browser repetition.
