# Threat model and review

Assets: database integrity, attribution accuracy, provider quota, local resources and any operator configuration. Trust boundaries: browser → Java API → Open Library; API → PostgreSQL. Both browser inputs and provider JSON are untrusted. Public guest users hold no private account authority.

| Risk / OWASP area | Implemented control | Remaining boundary |
| --- | --- | --- |
| Injection, XSS | bounded DTO validation, parameterized JDBC/JPA, React text escaping, no raw HTML | No rich text supported |
| SSRF / unsafe redirects | configured exact HTTPS openlibrary.org; no user URLs; redirects disabled except one same-origin ISBN-to-edition path | Deployment network egress policy still required; test/fixture profile alone permits loopback HTTP |
| Resource exhaustion | 200-character search, bounded pages, 1 MiB HTTP body, JSON depth/string limits, five-second timeout, 12-author limit, bounded caches, rate gate, 4 provider slots, 12 in-flight API calls, 24 servlet threads, 5 DB connections | Rate gates are per process/direct IP, not distributed or resistant to every NAT/proxy scenario; HTTP server infrastructure must protect slow clients before public use |
| Cross-origin guest writes | JSON-only, custom non-simple header, no CORS, reject cross-site Fetch Metadata, bounded Content-Length | This is guest intent protection, not authentication; direct scripts can call the public operation |
| Broken data integrity | exact identities, DB PK/FK/uniqueness, transactional writes and provenance, conflict rollback | Provider mistakes can remain source-supported mistakes; no independent fact verification |
| Misconfiguration / disclosure | loopback bind/DB ports, no forwarded-header trust, minimal health exposure, generic errors, OpenAPI off by default, ignore local env/logs | Future TLS reverse proxy and production static security headers need deployment-specific review |
| Sensitive data | no accounts, no analytics, no query/IP logging, ephemeral query/IP caches, no AI calls | Queries appear in URL/history and go to Open Library; contact User-Agent is operator configuration |
| Supply chain | exact dependency locks, wrapper distribution checksum/script checks, SHA-pinned Actions, read-only CI, no deploy/secrets | Pattern scan is not a comprehensive secret detector; scheduled dependency review remains necessary |

Java emits nosniff, frame denial, no-referrer, restricted permissions, API-only CSP and no-store. No browser HTML is served by Java. Development Vite is loopback-only; production must serve compiled assets with a frontend-compatible CSP (`default-src 'self'; script-src 'self'; style-src 'self'; connect-src 'self'; img-src 'self' data:; frame-ancestors 'none'; base-uri 'none'`) and equivalent headers. HSTS belongs on a future HTTPS boundary and is not asserted on local HTTP.

No cookies, accounts or session CSRF token flow exists. Same-origin selection cannot spend AI money. Rate limit failures and Retry-After pauses are explicit. Third-party content is never executed or rendered as HTML. No personal data is needed for canonical book storage.

Release review findings and regression outcomes are recorded in RELEASE_READINESS.md. These controls do not constitute a production penetration test.
