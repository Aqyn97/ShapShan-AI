# Threat model and review

## Week 4 release review — 2026-12-04

New boundaries: compiled HTML served by Java, category feedback, static reviewed contextual input and production PostgreSQL TLS. Production validation runs before the datasource; rejects insecure TLS/nonvalidating factories/duplicate options/URL credentials, mixed fixture profiles and unsafe HTTPS origins. The non-root image omits secrets, drops capabilities and supports read-only storage. API CSP remains restrictive; the frontend CSP permits only self scripts/styles/connect and no raw HTML. Real hosting TLS/proxy/egress/slow-client limits remain unverified until authorized deployment.

PostgreSQL serializes provider starts and pauses across overlap/restart without HTTP transactions. Feedback accepts only five enums and stores a private salted hash under shared rate limits; no anonymous guest correction/withdrawal authority is granted. Retention is an operator-enforced 90-day target, not automatic deletion. Immutable history is retained. Direct proxy IPs share quotas; arbitrary forwarded headers are never trusted.

Known-advisory checks: npm audit and 103 Java runtime coordinates queried against OSV reported no known findings in the observed sets. Docker Scout required sign-in; checksum-verified Trivy 0.77.0 supplied local runtime OS coverage instead. The base image had three unique high and four medium advisories (BusyBox/OpenSSL/Expat/zlib), addressed with exact vendor package pins on both architecture indexes. Final all-severity scan and rebuilt-container outcomes are recorded in WEEK4_VERIFICATION.md. No penetration test, zero-vulnerability guarantee, full WCAG certification or independent human approval is claimed. Focused implementing-agent review and regression findings are in RELEASE_READINESS.md.

## Historical Week 1–3 notes

The following sections preserve the earlier milestone design and observations. Current Week 4 contracts above supersede their planned production/pacing statements.

Assets: database integrity, attribution accuracy, provider quota, local resources and any operator configuration. Trust boundaries: browser → Java API → Open Library; API → PostgreSQL. Both browser inputs and provider JSON are untrusted. Public guest users hold no private account authority.

| Risk / OWASP area | Implemented control | Remaining boundary |
| --- | --- | --- |
| Injection, XSS | bounded DTO validation, parameterized JDBC/JPA, React text escaping, no raw HTML | No rich text supported |
| SSRF / unsafe redirects | configured exact HTTPS openlibrary.org; no user URLs; redirects disabled except one same-origin ISBN-to-edition path | Deployment network egress policy still required; test/fixture profile alone permits loopback HTTP |
| Resource exhaustion | 200-character search, bounded pages, 1 MiB HTTP body, JSON depth/string limits, five-second timeout, 12-author limit, bounded caches, rate gate, 4 provider slots, 12 in-flight API calls, 24 servlet threads, 5 DB connections | Rate gates are per process/direct IP, not distributed or resistant to every NAT/proxy scenario; HTTP server infrastructure must protect slow clients before public use |
| Cross-origin guest writes | JSON-only, custom non-simple header, no CORS, reject cross-site Fetch Metadata, bounded Content-Length | This is guest intent protection, not authentication; direct scripts can call the public operation |
| Broken data integrity | exact identities, DB PK/FK/uniqueness, transactional writes and provenance, conflict rollback | Provider mistakes can remain source-supported mistakes; no independent fact verification |
| Misconfiguration / disclosure | loopback bind/DB ports, no forwarded-header trust, minimal health exposure, generic errors, OpenAPI off by default, ignore local env/logs | Future TLS reverse proxy and production static security headers need deployment-specific review |
| Sensitive data | no accounts, no analytics, no query/IP logging, ephemeral query/IP caches, disabled-by-default optional AI | Queries appear in URL/history and go to Open Library; contact User-Agent is operator configuration |
| Supply chain | exact dependency locks, wrapper distribution checksum/script checks, SHA-pinned Actions, read-only CI, no deploy/secrets | Pattern scan is not a comprehensive secret detector; scheduled dependency review remains necessary |

Java emits nosniff, frame denial, no-referrer, restricted permissions, API-only CSP and no-store. No browser HTML is served by Java. Development Vite is loopback-only; production must serve compiled assets with a frontend-compatible CSP (`default-src 'self'; script-src 'self'; style-src 'self'; connect-src 'self'; img-src 'self' data:; frame-ancestors 'none'; base-uri 'none'`) and equivalent headers. HSTS belongs on a future HTTPS boundary and is not asserted on local HTTP.

No cookies, accounts or session CSRF token flow exists. Same-origin selection cannot spend AI money. Rate limit failures and Retry-After pauses are explicit. Third-party content is never executed or rendered as HTML. No personal data is needed for canonical book storage.

Release review findings and regression outcomes are recorded in RELEASE_READINESS.md. These controls do not constitute a production penetration test.

## Week 2 controls and residual limits

Persistent queue/admission/AI quotas survive restarts and coordinate instances using one PostgreSQL database. Global request pacing outside this application is not controlled: other projects on the same Groq organization consume its quota. Owner billing confirmation is mandatory; local token limits are not a billing guarantee.

Immutable snapshots and composite claim FKs prevent cross-content substitution. Publication rechecks the lease at the end of its transaction, including a regression for expiry mid-publication. Quota reservations precede external transmission and remain consumed after uncertain outcomes. Model output cannot supply prose, URLs, metadata or executable actions; eligible IDs alone are insufficient to prove underlying source truth. Sources stay untrusted, and React escapes rendered values.

Operator withdrawal is SQL-only. Salted admission hashes remain in job history for audit; no raw IP is persisted. Job/report IDs are public guest identifiers, not confidential authorization tokens. Public polling inherits the existing request quota and does not reveal internal workers or secrets. Fixture AI exists only in the isolated fixture profile, never the normal profile.

Metrics research.jobs (bounded state labels), research.ai.reservations, research.submissions, research.completed, research.failed, research.validation_rejected, research.ai_fallback and research.latency, research.lease_recovery, research.quota and research.ai_outcome remain internal; Actuator still exposes only health. Diagnose stuck work by comparing lease_until with UTC time and checking safe job failure categories. Do not manually reissue uncertain AI requests or delete reservations. API key configuration is redacted; prompts/raw responses are not logged or persisted.

## Week 3 review boundaries — 2026-12-02

Additional trust boundary: Java → MusicBrainz fixed HTTPS origin. Literal quoted Lucene fields and strict URI variable encoding prevent caller-supplied operators or reserved URL characters changing query structure. Complete MBIDs, no arbitrary URLs, disabled redirects and returned-identity equality prevent SSRF and silent recording merges. Malformed arrays, dates, duration, identifiers, oversized bodies and invalid JSON fail closed. Source-policy/typed identity checks and linked-entity source triggers protect category and entity scope.

Review identified a Music limiter race: sleeping while holding its monitor could delay publication of an in-flight Retry-After. Waiting now releases the monitor and rechecks shared backoff before admission; a concurrent regression verifies one HTTP request only. Original recording, linked composition and release credits retain separate database references. Music sources cannot attach to books or unrelated recordings. Disjoint evidence policies and immutable snapshot composite FKs reject foreign claims; category-aware fingerprints prevent strategy/cache confusion.

No restricted artwork/tags/annotations/lyrics/audio enter inference or public screens. Provider values are React-escaped text. Credits are contextual source statements, not independent factual verification or inferred songwriter/producer status. Operator contact is read privately and used only as upstream identification. AI credentials never enter DTOs/logs/screenshots. Fixture HTTP/inference overrides remain test/fixture-only. No broad penetration test, distributed provider pacing, production deployment or capacity guarantee is claimed.
