# Skeptical release review — 2026-12-04

A separate review pass by the implementing agent covers the application across Weeks 1–4. This is not independent human approval or a penetration test.

| Area / finding | Severity | Resolution and evidence |
| --- | --- | --- |
| Provider pacing/backoff was process-local and could diverge on overlap/restart | Material medium | PostgreSQL admission/pause rows; independent coordinator instances, concurrent calls, provider isolation, restart/pause and no-transaction HTTP regressions |
| Context values initially omitted identity/revision/review metadata from the immutable value | Medium | Preserve these fields in each new contextual value; PostgreSQL snapshot assertion |
| Complete contextual units can exceed the bounded AI envelope | Medium | Whole twice-encoded byte budget, maximum four, unchanged final provider guard, no truncation; oversized-unit regression and two genuine successful selections |
| Feedback accessible name included option text | Medium | Explicit label/select binding; exact-label real backend feedback journeys at three viewports |
| New context made the old universal “no audience recommendations” disclaimer inaccurate | Low | New reports disclose original source-linked wording, subjective suggestions and no comprehensive analysis; historical reports remain unchanged |
| HTTPS-origin rejection response needed the same API security headers | Low | Headers set before early rejection; production filter and container checks |
| Known Java/npm advisories | No finding in observed sets | npm audit zero known advisories; OSV query for 103 runtime coordinates returned no entries. Point-in-time, incomplete security coverage |
| Runtime OS advisories discovered after the first checkpoint | High / medium | Checksum-verified Trivy 0.77.0 found seven unique advisories / 13 package findings; exact vendor fixes pinned, final all-severity scan zero known findings across 73 runtime OS packages, and production browser/TLS/restart verification passed again. No account/payment change |
| Hosted redirect fixture used a shared 250 ms ordinary-response deadline | Medium (test reliability) | Normal fixture allowance 2s; dedicated timeout explicitly retains 250 ms, valid delayed payload, exact RESPONSE_TIMEOUT and one-request assertions. Production timeouts/redirect behavior unchanged |
| Independent human usefulness / semantic quality | External prerequisite | Rubric and 20 honest cases prepared, zero human reviews; 12 previews/eight versions/two published identities disclosed |
| Public infrastructure / proxy / cost / registration | External prerequisite | No deployment; exact gates and local package in DEPLOYMENT.md |

Review checked exact work/edition/recording/composition identities and returned-ID equality, PostgreSQL uniqueness/ON CONFLICT, scoped source constraints, narrow transactions, sorted shared writes, cross-content composite FKs, immutable snapshots/claims, publication's final lease/fence check, reservation-before-transmission and UNKNOWN/no-retry behavior. Existing concurrency, rollback, stale-worker and expiry-mid-publication tests remain required. V1–V3 are untouched; actual populated V4 comparison and recovery restore are separate from fixture tests.

Provider requests retain fixed host allowlists, no general redirects, size/time/identifier bounds and conservative pacing; cache weights are wire budgets rather than invented JVM measurements. Saved reports read from PostgreSQL during outages. Failure categories contain no payload/query/contact. Guest JSON/body/header/Fetch Metadata protections remain, feedback adds no modification authority and production does not trust forwarded client headers.

The UI renders escaped text and approved HTTPS source URLs, not HTML. Original CSS/SVG assets preserve cover licensing restrictions. Production configuration rejects unsafe TLS before datasource initialization, serves explicit SPA routes, preserves API JSON errors and sets CSP/HSTS/cache boundaries. Real local HTTPS/TLS PostgreSQL, non-root read-only/capability-dropped runtime, no-inference demos and restart persistence were exercised. No external hosted security or capacity certification follows.

No unresolved critical, high or material medium implementation findings were identified in this pass after fixes. External release prerequisites and scanner/sample limitations remain explicit. Final full-suite, privacy, complete diff and remote checks are required after this review before publication; actual outcomes are in WEEK4_VERIFICATION.md.
