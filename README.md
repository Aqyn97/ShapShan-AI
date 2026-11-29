# ShapShan AI

**Understand more. Search less.**

An English, public-guest book discovery website that helps readers find the right work, distinguish editions, and follow factual metadata back to its source. Built by Tulegen Yerassyl, SDU University, Kazakhstan.

## Current milestone

Week 1 is implemented and deterministic local checks are passing. Live Open Library verification requires the operator contact User-Agent; hosted CI and publication status are recorded in [release readiness](docs/RELEASE_READINESS.md). No production deployment is claimed.

Implemented:

- Title, author and ISBN-10/13 discovery through a real Java Open Library adapter, including combined title/author queries.
- Explicit candidate selection, exact work/edition/author identity and stable UUID canonical records.
- PostgreSQL uniqueness, atomic conflict handling, ordered contributor locks and transactional provenance. Repeated/concurrent selection reuses canonical works.
- Checksum validation, ISBN-10 → equivalent ISBN-13 normalization, separate edition ownership and conflict rollback.
- Visible source records and normalized field evidence, including missing metadata indicators.
- Bounded/coalesced provider caches, one request/second provider pacing, size/time limits, Retry-After pauses and understandable failures.
- Responsive premium dark React website, semantic controls, keyboard access and loading/empty/error states.
- Deterministic backend, PostgreSQL, frontend and full-stack browser tests; read-only GitHub Actions workflow.

Music and AI interpretations are planned. There is no inference, registration, authentication, payment or paid fallback.

![Running ShapShan AI homepage](docs/screenshots/homepage.png)

Actual local application screenshot, captured with Playwright. Artwork is original CSS, not third-party book covers.

## Architecture

```text
React / TypeScript / Vite
  └─ same-origin /api → Java 21 / Spring Boot 4.1.3
                         ├─ Open Library: RestClient + bounded Caffeine caches
                         └─ PostgreSQL 17.12: Flyway + JPA reads / atomic JDBC writes
```

A modular monolith organized by feature. Provider fetching completes before transactional canonical persistence. Facts and evidence commit together. No title-based identity merging or speculative Week 2 tables.

Frontend: React 19, strict TypeScript 5.9, React Router, TanStack Query, Lucide. Backend: MVC, Validation, Jackson 3, Data JPA/JDBC, Flyway, Caffeine, Actuator, Springdoc. Testing: JUnit, MockWebServer, Testcontainers 2, Vitest, Testing Library, Playwright and axe.

## Run locally

Requires Java 21, Docker Desktop, Python 3.11+, Node **24.22.1** (see `.nvmrc`) and npm. Maven Wrapper downloads Maven 3.9.12 automatically. Maven dependencies, npm packages, PostgreSQL/Testcontainers images and Chromium require first-run internet downloads. The lightweight topology uses a single database container plus host Java/Vite processes.

From the repository root:

```bash
nvm install
nvm use
cp .env.example .env
# Edit .env: choose a local POSTGRES_PASSWORD and your real Open Library contact email.
# Keep User-Agent quoted. Example/noreply addresses cannot enable outbound requests.
cd frontend
npm ci
cd ..
./scripts/dev.sh
```

If `.env` already exists, retain your local configuration instead of replacing it. It is ignored by Git. The app starts without a configured contact but live provider requests fail closed until the contact is set. No registration is submitted automatically.

- Website: [localhost:5173](http://localhost:5173)
- API health: [localhost:8081/api/v1/health](http://localhost:8081/api/v1/health)
- PostgreSQL: loopback port **55432**, dedicated Compose project **shapshan-ai** and its named volume.
- Set `OPENAPI_ENABLED=true` before startup for [OpenAPI JSON](http://localhost:8081/v3/api-docs). It is off by default; no Swagger UI is bundled.

`DB_PORT`, `SERVER_PORT` and optional `FRONTEND_PORT` are configurable. Vite's proxy reads `SERVER_PORT`. Stop the development processes with Ctrl+C. Stop only this project's database with:

```bash
docker compose --env-file .env -f infra/compose.yml stop
```

The stop command preserves data. Do not run broad Docker prune or volume deletion commands. No other portfolio project's containers or volumes are touched.

## Verify

With Docker Desktop running and Node 24 selected:

```bash
cd frontend
npm ci
npx playwright install chromium
cd ..
./scripts/verify.sh
```

Separate commands:

```bash
(cd backend && ./mvnw -B -ntp verify)
(cd frontend && npm run typecheck && npm run lint && npm test && npm run build)
python3 scripts/e2e.py
python3 scripts/check-wrapper.py
python3 scripts/check-repository.py
git diff --check
```

The browser harness starts the actual Java backend and a disposable PostgreSQL container against a **synthetic Open Library-shaped HTTP server**. It cleans up only its own processes/container. Ports 8081, 5173, 55433 and 18082 must be free. Browser cases explicitly identify the one API-mocked failure test; other service journeys use the actual backend/database. Normal CI never calls Open Library or AI services.

For a separately recorded live smoke, start the normal stack with a real contact configured, then run `python3 scripts/live-smoke.py`. This performs three controlled title/author/ISBN searches through Java. Fixture success does not establish live provider readiness.

Production build, without deployment: `./scripts/build.sh`. Outputs are `backend/target/shapshan-api-0.1.0.jar` and `frontend/dist`. Future hosting requires an HTTPS same-origin reverse proxy, SPA history fallback, frontend security headers, trusted proxy design and network egress restrictions.

## Evidence in the UI

![Running book details with a visible source trail](docs/screenshots/book-fixture.png)

This genuine full-stack screenshot uses **synthetic fixture metadata**. It illustrates the source/evidence UI and does not claim a successful live book lookup. Production-source links use Open Library identifiers.

Open Library is a community catalog. Metadata is **source-supported**, not independently verified. Work dates may be absent even when search indexes have a first-publication year; the UI preserves that distinction. Only structured bibliographic facts are retained. No descriptions, covers, full book texts or lyrics are displayed or retained. Unrelated fields in upstream records are discarded.

## Limits and next milestone

Caches and abuse controls are single-instance. Canonical data is an immutable snapshot; there is no refresh/version-history interface. ISBN lookup follows the provider's selected edition rather than enumerating all duplicate ISBN catalogue records. No artwork rights are assumed. There are no AI reports or music APIs. The operator must configure the Open Library contact and review registration/policy before regular public operation. There is no public deployment or project open-source license grant.

Week 2 is planned: PostgreSQL durable research jobs, evidence-grounded optional free-tier interpretations, facts-only fallback and report caching. No Week 2 endpoints or tables are created.

See [architecture](docs/ARCHITECTURE.md), [decisions](docs/DECISIONS.md), [API](docs/API.md), [database](docs/DATABASE.md), [provider policy](docs/DATA_PROVIDERS.md), [threat model](docs/THREAT_MODEL.md), [roadmap](docs/ROADMAP.md), [release readiness](docs/RELEASE_READINESS.md) and [third-party notices](THIRD_PARTY_NOTICES.md).
