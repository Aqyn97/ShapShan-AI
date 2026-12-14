# ShapShan AI interview guide

Source review: 2026-12-14. This guide describes release candidate 1.0.0-rc.1. Repository visibility is public; a public application URL and independent human semantic approval are not established. Engineering was agent-assisted. Practise the explanations and exercises independently; repository complexity is not evidence of the owner's unaided ability.

## 30-second introduction

“ShapShan AI helps guests find books and recordings and inspect source-linked reports. It uses Java 21, Spring Boot, React and PostgreSQL in one modular monolith. The backend preserves exact provider identities, stores field-level evidence and runs durable research jobs with leases and fenced publication. AI is optional and only orders approved evidence IDs. This is a locally verified portfolio release candidate, without a verified public application deployment.”

## Two-minute technical explanation

“Discovery uses bounded Open Library and MusicBrainz adapters. A user selects a provider ID, then Java resolves metadata before starting a short persistence transaction. PostgreSQL unique constraints arbitrate concurrent inserts. A book work stays distinct from an edition, and a recording stays distinct from its composition and release credits.

“Research admission freezes eligible evidence into an immutable snapshot and creates or reuses a durable PostgreSQL job. Two local worker slots acquire queued jobs with row locks and SKIP LOCKED. A lease allows crash recovery; the worker ID and increasing fence reject stale workers. Publication writes a report, claims and current pointer atomically and checks the lease again at the end, so expiry rolls the whole transaction back.

“Reports work without AI. When explicitly enabled with private Free-only confirmation, AI selects IDs from a small eligible contextual set. Java validates the selection and retains original values and source URLs. One persistent Books/Music quota ledger reserves before a call; an uncertain result is consumed rather than retried. Open Library storage permission does not permit sending that metadata to inference.

“The production container serves compiled React and JSON from the same Java origin. Flyway owns migrations and Hibernate validates. Tests use real disposable PostgreSQL, synthetic provider HTTP servers, browser journeys and accessibility scans. The separate production harness checks TLS and persistence after restart. Human semantic review and public-hosting verification remain pending.”

## Architecture walkthrough

Start with [ARCHITECTURE.md](ARCHITECTURE.md), then navigate the feature packages under `backend/src/main/java/kz/shapshan`:

| Boundary | Responsibilities and reading path |
| --- | --- |
| `search`, `integrations`, `catalog` | `SearchRequest` validates discovery; `OpenLibrary` maps metadata; `OpenLibraryClient` enforces transport limits; `CatalogStore` persists identity/evidence; `ContentCatalog` dispatches typed details |
| `music` | `MusicQuery`, `MusicBrainz`, `MusicHttpClient`, `MusicStore`: exact MBIDs, scoped credits and bounded provider reads |
| `providers` | `ProviderCoordinator` persists admission times/pauses; `CacheBudget` bounds cache weight; `ProviderDiagnostics` exposes safe categories |
| `research` | `ContextLibrary`, `ResearchStore`, `ResearchWorker`, `AiQuota`, `EvidenceEligibility`, `AiSelectionValidator`, `UnderstandingRenderer` |
| `configuration`, `shared` | `GuestSecurityFilter`, explicit `ApiFailure` and Problem Details mapping in `ApiErrors` |
| `release`, `feedback`, `operations` | Production settings/static routes/demo seeding, private category feedback and minimal database health |
| Frontend | `App.tsx`, `Music.tsx`, `Research.tsx`, `Understanding.tsx`, `Sources.tsx`; `api.ts` handles same-origin fetch/problem responses |

These are package boundaries inside one Spring Boot application. There is no JPMS module system, broker, microservice mesh, login server or Spring Security authentication flow. JPA reads the canonical entity; explicit JDBC handles most integrity-sensitive writes and joins. Constructor injection makes dependencies visible. DTO records cross HTTP boundaries; entities do not.

## Trace a request without AI assistance

For book selection, read [CatalogController.java](../backend/src/main/java/kz/shapshan/catalog/CatalogController.java), [OpenLibrary.java](../backend/src/main/java/kz/shapshan/integrations/OpenLibrary.java), [OpenLibraryClient.java](../backend/src/main/java/kz/shapshan/integrations/OpenLibraryClient.java) and [CatalogStore.java](../backend/src/main/java/kz/shapshan/catalog/CatalogStore.java).

1. React sends `POST /api/v1/catalog/books/resolve` with work ID, optional edition ID, JSON and `X-ShapShan-Guest: 1`.
2. The guest filter checks request rate, bounded body, mutation headers and concurrent capacity. Production also checks a supplied Origin against the configured origin.
3. Bean Validation rejects malformed provider IDs. The controller calls the provider outside the persistence transaction.
4. The adapter validates allowlisted destinations, contact configuration, identities, timeouts, response size and metadata. Provider admission uses its own short transaction, commits, then waits/calls HTTP outside transactions.
5. `CatalogStore.persist` inserts with `ON CONFLICT`, retrieves and locks the winning canonical row, and writes facts plus evidence in one transaction. An edition belonging to another work produces 409 and rollback.
6. The controller returns 200 with canonical `{id}` and Location. Details/source reads use that UUID. Repeating resolution reuses the canonical identity.

For research, trace [ResearchController.java](../backend/src/main/java/kz/shapshan/research/ResearchController.java) → `ContextLibrary.enrich` → `ResearchStore.submit` → `ResearchWorker` → optional `AiQuota`/provider → `ResearchStore.publish`. Admission normally returns 202, while a cached report returns 200. The browser polls active jobs and navigates to `/reports/{uuid}`. Reading a report does not call inference.

Debug with a synthetic test: locate the first incorrect boundary, inspect safe failure categories, compare SQL constraints and fixture expectations, then add a regression. Never print private payloads, queries, IPs or credentials to diagnose an error.

## Database relationships and migration ownership

Read [DATABASE.md](DATABASE.md) and migrations [V1](../backend/src/main/resources/db/migration/V1__book_catalog.sql), [V2](../backend/src/main/resources/db/migration/V2__durable_research.sql), [V3](../backend/src/main/resources/db/migration/V3__books_and_music.sql), [V4](../backend/src/main/resources/db/migration/V4__release_operations.sql).

- `content_items` is the canonical BOOK/MUSIC root. Exact work IDs or recording MBIDs are unique; titles are display values.
- Books link contributors through `content_contributors`; editions belong to a work and have edition-scoped ISBN rows. An ISBN is not a global work identity.
- Music separates recordings, artists/ordered artist credits, works, release groups, releases and scoped credits. Release producer credits cannot become recording credits implicitly.
- `sources` belongs to content; `evidence_records` stores normalized field values. URL, provider, policy and scope constraints protect provenance.
- `research_snapshots` freezes evidence through `research_snapshot_evidence`. Jobs reference snapshots. Reports reference jobs; ordered claims refer to snapshot evidence with composite content/snapshot foreign keys.
- `research_current` points at a report; `research_withdrawals` hides an old report without deleting its immutable history.
- `ai_reservations` allows one reservation per job. `provider_control` holds shared pauses. `report_feedback` has report/category/client-hash uniqueness. `demo_reports` references prepared reports.

Flyway alone applies schema changes; Hibernate uses `ddl-auto: validate`, and open-in-view is disabled. Never edit an applied migration. An application rollback does not undo a migration; practise restore only in an isolated database.

## Guest security and ownership

There are no accounts, sessions or per-user report ownership. Public metadata reports are intentionally readable by UUID; a UUID is not an authorization secret. Guest protections constrain abuse and cross-origin mutations. The custom header plus JSON forces a browser preflight for cross-origin requests, and CORS is not enabled. There is no cookie-authenticated session requiring a login CSRF token. Production adds exact Origin checks, restrictive CSP, frame denial and no-referrer headers.

Research admission and feedback use a persistent salted hash derived from the direct connection address. Forwarded headers are untrusted, so a reverse proxy can cause visitors to share limits. Feedback has no guest read/update/delete endpoint and accepts predefined categories only. Administrative withdrawal uses private operator SQL. This design is unsuitable for storing private user documents without a separately approved authorization model.

## Transactions and concurrency

PostgreSQL's normal READ COMMITTED behavior is supplemented by explicit row/advisory locks and constraints; the application does not claim global SERIALIZABLE isolation. Book/Music insert races are resolved by uniqueness and `ON CONFLICT`. Related writes use canonical row locks; shared contributor insertion uses sorted IDs to avoid reversed lock ordering.

Research admission serializes its quota/deduplication decisions with an advisory transaction lock and retains database uniqueness. Workers acquire queued rows with `FOR UPDATE SKIP LOCKED`; leases last 90 seconds, attempts are bounded to three, and retry delay is five seconds. Two local worker slots bound execution. Publication locks job/content, assigns a version, inserts claims, updates the pointer and rechecks worker/fence/lease expiry at the end. A stale worker must fail even after writing provisional rows.

Provider and AI HTTP calls never belong inside the report transaction. `AiQuota.reserve` uses a separate short transaction and checks lease ownership. A reservation is never reused, including UNKNOWN outcomes. This protects the free-only budget but cannot make a network side effect exactly once. Shared database coordination is tested; full multi-instance hosted capacity is not certified.

## Testing strategy and reproduction

Follow README prerequisites, including Node 24, Java 21, Docker, Python and installed Playwright Chromium. Run `./scripts/verify.sh`. It runs wrapper policy, backend `./mvnw -B -ntp verify`, locked frontend install/typecheck/ESLint/Prettier/Vitest/build, `python3 scripts/e2e.py`, repository policy and whitespace checks. Separately run `docker build -t shapshan-ai:1.0.0-rc.1 .` and `python3 scripts/production-check.py`.

| Layer | Evidence to explain |
| --- | --- |
| Unit/provider | `SearchRequestTest`, `IsbnTest`, `OpenLibraryTest`, `MusicBrainzTest`, `GroqResearchProviderTest`: malformed IDs, escaping, timeouts, payload limits and status distinctions |
| Database | `CatalogIT`, `MusicIT`, `ResearchIT`, `ReleaseIT`, `UpgradeIT`: real PostgreSQL uniqueness, concurrency, rollback, lease expiry, immutability, quotas and populated migrations |
| UI | `App.test.tsx`, `Music.test.tsx`, `Research.test.tsx`, `Understanding.test.tsx`: form/error/report interactions |
| Full stack | `frontend/tests/journey.spec.ts` through real Java/PostgreSQL plus synthetic upstream; three viewport projects, keyboard and axe checks |
| Production | `scripts/production-check.py`: non-root image, unsafe configuration rejection, local HTTPS/verified PostgreSQL TLS, prepared reports and restart persistence |

Surefire runs unit tests and Failsafe runs `*IT`; missing Docker is a failure, not permission to replace PostgreSQL. Synthetic AI is restricted to `fixture` and labeled. Historical live provider/model observations are separate from these deterministic checks. Automated axe is not a complete manual accessibility assessment. Exact dated outcomes belong in [FINAL_ACCEPTANCE_AUDIT.md](FINAL_ACCEPTANCE_AUDIT.md).

## Three technical tradeoffs

1. **Monolith and PostgreSQL queue:** one deployable and transactional integrity suit this portfolio. The queue needs lease/recovery logic and consumes database polling resources. A broker is unnecessary at the demonstrated scale.
2. **Immutable evidence snapshots:** reports remain reproducible and attributable, including after source changes. Storage grows and corrections require withdrawal/new versions instead of overwriting history.
3. **Evidence-ID AI organization:** bounded structured output limits unsupported prose and preserves values. It provides less expressive interpretation, has a small eligible library and cannot establish source truth or independent semantic accuracy.

## Twenty realistic interview questions

1. **Why Java records for requests/responses?** They make DTO fields explicit and provide immutable component references and value semantics. Nested collections still need care; a record does not automatically deep-copy mutable values. See controller records and `ResearchStore` DTOs.
2. **Where does validation happen?** Bean Validation checks resolve DTO shapes, `SearchRequest`/`MusicQuery` enforce domain bounds and normalization, adapters validate upstream identity, and PostgreSQL constraints enforce persisted integrity. Each protects a different boundary.
3. **Why is check-before-insert insufficient?** Two transactions can both observe absence. `CatalogStore.persist` relies on unique work/edition constraints, `ON CONFLICT` and the winning row. See `CatalogIT` concurrent selection tests.
4. **Why not use the title as a key?** Distinct works/editions/recordings can share titles. Exact Open Library IDs and MusicBrainz MBIDs preserve provider identity and scoped relationships.
5. **How do Spring transactions apply here?** Calls through injected Spring proxies apply `@Transactional`; internal self-calls do not create a new intercepted transaction. Public store entry points establish the short boundary. Do not move provider work into them or assume adding an annotation to a private helper creates a transaction.
6. **What rolls back an edition conflict?** `CatalogStore` throws unchecked `ApiFailure` inside its transaction. The new work, edition changes and provenance writes roll back together; existing rows remain. See `CatalogIT`.
7. **Why mix JDBC and JPA?** JPA supports the simple content entity read; JDBC makes conflict inserts, locks, JSONB, queue operations and composite relationships explicit. Both share the datasource/transaction manager. This is a deliberate implementation choice, not a requirement for every application.
8. **What is an N+1 query problem?** Loading N rows then lazily querying each relationship causes query growth. Open-in-view is disabled; Music details use five bounded queries. Some bounded write loops are intentional and are not proof that all queries are optimal. Inspect `MusicStore` and `CatalogStore`.
9. **How can two workers avoid processing the same queue row?** Acquisition locks eligible rows using `FOR UPDATE SKIP LOCKED` and updates ownership/lease/fence atomically. See `ResearchStore.acquire` and the competing-worker integration test.
10. **Why both a lease and a fence?** Expiry enables recovery; the increasing fence distinguishes an old acquisition from the current owner. Publication verifies both. Expiry during publication must roll back all writes; see `leaseExpiringDuringPublicationRollsBackAllWrites`.
11. **Is this exactly-once processing?** No. Work may be recovered, but publication is protected by ownership/constraints. Network outcomes can be uncertain. An existing AI reservation prevents another call for that job, even after UNKNOWN.
12. **How is quota reservation atomic?** `AiQuota.reserve` uses an advisory transaction lock, lease checks, daily/minute bounds and the reservation key. Concurrent callers cannot spend the same budget independently. `ResearchIT` tests concurrent reservations and restart/UTC behavior.
13. **How do you prevent cross-content evidence?** Composite foreign keys bind content, snapshot and claim identities. A snapshot trigger checks evidence eligibility. `ResearchIT.crossContentClaimRollsBackPublication` verifies rejection and rollback.
14. **What happens when a provider returns 429 or 503?** Adapters preserve failure semantics and Retry-After, persist a provider-specific pause and return a safe failure. An outage is not converted to an empty result. Other providers remain separate; see `ReleaseIT`.
15. **Why are HTTP calls outside transactions?** Waiting on providers while holding database locks/connections increases contention and makes failure recovery harder. `ProviderCoordinator` rejects admission inside an active transaction; metadata resolves before store persistence.
16. **How is SSRF constrained?** Provider origins and URL shapes are allowlisted; arbitrary user URLs are not accepted. Redirects are disabled except a tightly validated same-origin ISBN-to-edition case. Fixture loopback origins require test/fixture profiles. See `OpenLibraryClient`, `MusicHttpClient` and production profile validation.
17. **What protects SQL, HTML and browser mutations?** JDBC binds values instead of concatenating user SQL; React escapes text without raw HTML; source destinations have backend constraints. Guest mutations require bounded JSON and a custom header, no CORS is enabled, and production checks Origin. These controls do not replace authentication if private ownership is added.
18. **How is model output validated?** `EvidenceEligibility` chooses permitted policies/categories under a whole-unit byte budget. `AiSelectionValidator` requires the supported schema, unique IDs and membership in that set. Java keeps original values; unsupported output falls back to facts.
19. **How do you evolve the database safely?** Add a Flyway migration, retain prior migration bytes, test both fresh and populated upgrades with real PostgreSQL, and verify immutable historical rows. Back up privately and test restore before an approved schema release; application rollback alone cannot reverse SQL.
20. **What can you honestly claim from CI?** The exact tested commit passed the observed automated checks. That does not establish public deployment, human semantic accuracy, a complete penetration test or capacity. Read the workflow and dated audit, then name what was mocked and what used real Java/PostgreSQL.

## Five independent coding exercises

Do these on local practice branches without changing the published contracts. Write a short explanation before coding, use synthetic inputs, and run relevant checks. Do not commit credentials, private payloads or development data.

1. **ISBN reasoning:** read `Isbn` and `IsbnTest`, manually compute one ISBN-13 check digit, then add parameterized edge-case tests for equivalent ISBN-10/13 normalization and invalid separators/checksums. Acceptance: valid equivalence holds, invalid forms fail without changing accepted contract bounds.
2. **Prove rollback:** in `CatalogIT`, independently construct a conflicting edition owner and assert that the losing transaction creates no orphan work/source/evidence rows. Explain which unique constraint and lock matter before running the test.
3. **Reproduce a stale worker:** using `ResearchIT`, acquire a lease, expire its database timestamp as the existing test does, recover the job under another worker, and attempt stale publication. Acceptance: no stale report/claim/current-pointer changes; the legitimate worker can complete. Keep any direct SQL mutation confined to the disposable test database.
4. **Provider isolation:** extend a MockWebServer-based test with malformed Music data followed by a valid Book request. Verify the safe status/category, bounded behavior and independent provider state. Use no real API or timing sleeps when an explicit fixture response suffices.
5. **Explain a query plan:** on disposable PostgreSQL, use EXPLAIN for a current-report lookup and a queue acquisition query with representative synthetic rows. Identify relevant indexes and write a proposal only if measured evidence supports one. Acceptance: explain locks, query growth and small-table sequential scans; make no speculative migration or production-data modification.

For each exercise, be able to reproduce the failure, explain the fix from source, describe a tradeoff and rerun tests without an agent. A reviewer can then assess your own competence separately from the repository's automated evidence.
