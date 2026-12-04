# Architecture

## Week 4 current architecture — 2026-12-04

The production image serves compiled React and JSON APIs from one Java origin. `release` owns fail-closed production configuration, static routes and reviewed demo seeding; `providers` owns shared PostgreSQL admission/pauses, bounded cause diagnostics and wire-weight cache budgets; `feedback` owns category-only private flags. `ContextLibrary` adds exact-ID original units before research admission; Java renders them from immutable report values. It never rewrites an old snapshot or fetches on report view.

Provider admission holds a short row lock, commits a next-start time, then any wait/network call occurs outside the transaction. PostgreSQL control survives process overlap/restart. Per-process semaphores still bound local work; global HTTP guest admission and end-to-end multi-instance capacity are not certified. Search timestamps disclose cache freshness; no stale-after-expiry response is introduced. Persisted reports need no provider access.

```mermaid
sequenceDiagram
  participant B as Browser
  participant A as Java API
  participant P as PostgreSQL
  participant W as Worker
  participant E as Allowlisted providers / optional AI
  B->>A: Select exact ID / submit research
  A->>P: Canonical insert, reviewed context, snapshot + idempotent job
  W->>P: Acquire SKIP LOCKED / lease + fence
  W->>P: Short provider admission / optional quota reservation
  W->>E: Bounded request outside transaction
  W->>W: Validate allowed IDs / preserve original values
  W->>P: Atomic publication + final lease/fence recheck
  B->>A: Read immutable report / sources
```

```mermaid
stateDiagram-v2
  [*] --> QUEUED
  QUEUED --> FETCHING: acquire lease/fence
  FETCHING --> GENERATING: optional eligible AI + new reservation
  FETCHING --> VALIDATING: facts only
  GENERATING --> VALIDATING: valid selection or safe fallback
  VALIDATING --> COMPLETED: atomic fenced publication
  FETCHING --> QUEUED: bounded lease recovery
  GENERATING --> QUEUED: bounded recovery / no reused AI reservation
  VALIDATING --> QUEUED: bounded recovery
  QUEUED --> FAILED: exhausted policy
  COMPLETED --> [*]
```

See DEPLOYMENT.md for topology and DATABASE.md for relationships. The historical Week 1–3 sections below describe their original checkpoints; Week 4 replaces their process-local production pacing and future static-serving statements.

## Historical Week 1–3 notes

The following sections preserve the earlier milestone design and observations. Current Week 4 contracts above supersede their planned production/pacing statements.

## Implemented Week 1

A Java-first modular monolith: Java 21, Spring Boot 4.1.3, MVC/Validation, Data JPA for canonical reads, JDBC for PostgreSQL atomic inserts, Flyway, Jackson, RestClient, Caffeine, Actuator and Springdoc 3.2.1. React 19, strict TypeScript, Vite 8, React Router and TanStack Query render the website.

```mermaid
flowchart LR
  Browser[React website] -->|same-origin /api| API[Spring MVC]
  API --> Search[Search and provider adapter]
  Search --> Cache[Bounded Caffeine caches]
  Search -->|approved HTTPS only| OL[Open Library]
  API --> Catalog[Catalog and evidence]
  Catalog -->|JPA reads / atomic JDBC writes| PG[(PostgreSQL 17)]
```

Feature packages are catalog, search, integrations, evidence, configuration, shared and operations. Each contains active Week 1 behavior. Resolution first fetches bounded metadata, then invokes a separate transactional store. `ON CONFLICT DO NOTHING`, exact external IDs, per-work row locking and uniqueness handle competing inserts. Work, edition and contributor identities remain distinct. Sources retain immutable factual snapshots.

Local topology is one PostgreSQL container plus host Java and Vite processes. PostgreSQL uses 384 MiB; Java uses 384 MiB heap in scripts; Hikari has five connections and Tomcat has at most 24 request threads. No additional service is needed. Dependencies and browser downloads consume disk on first run.

Production target (not deployed): static frontend and API behind a single HTTPS origin, `/api` reverse proxy and SPA history fallback. No CORS is enabled. Bind and forwarding trust must be explicitly reviewed for any future container/reverse proxy deployment. Restrict network egress at the deployment boundary to the provider and required infrastructure; the current application also validates the provider origin and redirect paths.

## Week 1 design context

The Week 1 plan anticipated PostgreSQL durable research jobs, report persistence and claim-level evidence; these are implemented in Week 2 below. Optional free-tier AI consumes curated evidence; factual metadata remains deterministic. No Redis, queue broker, vector database, Python service, microservice or paid fallback is planned for this milestone.

## Week 2 research implementation

The research package adds a PostgreSQL durable queue, immutable evidence snapshots, reports, claims and a persistent quota ledger. Two bounded worker threads poll every second. PostgreSQL admission/acquisition locks coordinate multiple application instances; SKIP LOCKED selects queued work. No network request occurs inside a research database transaction. Context collection, optional AI selection and local validation precede atomic publication. Java renders factual values; AI can only select/reorder eligible snapshot IDs. No free-text literary interpretation or generated summary is supported.

Facts-only reports work without credentials. Wikidata is optional and disabled by default. Two original curated work/edition explanations are explicitly agent-reviewed, not independent human semantic approval. The fixture profile provides a synthetic AI selector only for disposable browser verification. The normal profile has no synthetic inference fallback.

Snapshot fingerprints use canonical JSON with UTC instants and explicit scope/language/schema/prompt/validator/model markers, independent of the host timezone. No literary narrative is generated: AI may organize eligible evidence IDs only.

## Week 3 shared Books and Music architecture — 2026-12-02

The canonical `content_items` root now has immutable BOOK/MUSIC identity. Books retain exact Open Library work IDs and all existing UUIDs; Music uses a unique recording MBID. Category-specific tables hold recording, composition links, ordered artist credits, sampled releases and scoped contributor relationships. MusicBrainz lookup completes before the short atomic persistence transaction. No title matching, inferred producer credit or fake book identifier is used.

The `music` feature owns literal-query discovery, bounded normalization and storage; `ContentCatalog` dispatches reads using the persisted category. The existing research worker dispatches context collection using that same category. One queue, lease/fence publication path, snapshot/report store and quota ledger serve both categories. Music and book inference policies are disjoint. Existing book fingerprint markers remain unchanged; Music adds category/recording scope and prompt `music1`. Historical report headers still come from immutable snapshot evidence.

One shared MusicHttpClient gates search and selected-recording collection at one request/second with two admitted callers. Search results never trigger per-candidate lookups. Selected recording collection makes one recording lookup and at most two sampled release lookups; nested work relationships need no recursive traversal. PostgreSQL and the existing two worker threads are reused; no extra service is introduced. Multi-instance provider pacing and production capacity are outside this local milestone.
