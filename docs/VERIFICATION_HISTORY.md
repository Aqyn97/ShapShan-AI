# Historical milestone README

Preserved Week 1–3 record; current product and release status are in README.md and RELEASE_READINESS.md. Statements of future Week 4 work below describe their historical checkpoint.

# ShapShan AI

**Understand more. Search less.**

An English, public-guest Books and Music website for selecting exact works, editions and recordings, then following source-supported facts and scoped credits back to their evidence. Built by Tulegen Yerassyl, SDU University, Kazakhstan.

## Week 3 Books and Music

MusicBrainz recording search supports title, artist and combined literal queries. Select an exact recording to inspect ordered artist credits, linked compositions, sampled releases and explicitly scoped writing/production relationships. Missing metadata remains unavailable; release samples do not establish earliest release. Only reviewed CC0 core fields are retained. Original CSS artwork avoids third-party cover rights.

Books and Music share canonical roots, durable research jobs, immutable reports, evidence validation and one persistent free-only quota ledger. **Research this recording** works without AI; optional AI selects/orders eligible evidence IDs. No audio analysis, lyrics, generated mood or unsupported listening recommendations are supplied. Existing book identities, historical report URLs and compatible book fingerprints are preserved.

Status: **Week 3 complete and fully verified for the approved metadata/evidence-organization scope**, **2026-12-02**. Final local checks passed: **174 backend unit/provider/evaluation, 44 PostgreSQL, 21 frontend and 36 browser tests**, plus formatting/build/policy checks. [Hosted implementation CI 46906315305](https://github.com/Aqyn97/ShapShan-AI/actions/runs/46906315305) passed. Actual migration, live-provider, inference and remaining limits are recorded in [release readiness](RELEASE_READINESS.md). Week 1/2 historical acceptance follows below.

Observed live Music acceptance: Midnight City recording `e83bc6ba-eff9-412c-8c11-5153672f25e7`, distinct composition and scoped production/writing credits, five sampled releases, 47 source fields, canonical reuse and immutable facts report. One real Groq request selected four eligible IDs and published an AI-organized report: **962 input + 210 output = 1172 tokens**. Existing Book history and two prior reservations were preserved. Provider 502/503 failures also occurred; the bounded browser campaign reused the successful three-result live source page. No provider uptime or human music-quality claim is made.

| Genuine normal-stack capture | Desktop | Mobile |
| --- | --- | --- |
| Unified homepage | [View](screenshots/week3-home-live-desktop.png) | [View](screenshots/week3-home-live-mobile.png) |
| Book search | [View](screenshots/week3-book-search-live-desktop.png) | [View](screenshots/week3-book-search-live-mobile.png) |
| Music search | [View](screenshots/week3-music-search-live-desktop.png) | [View](screenshots/week3-music-search-live-mobile.png) |
| Recording details | [View](screenshots/week3-music-details-live-desktop.png) | [View](screenshots/week3-music-details-live-mobile.png) |
| Music facts report | [View](screenshots/week3-music-facts-live-desktop.png) | [View](screenshots/week3-music-facts-live-mobile.png) |
| Actual Music AI organization | [View](screenshots/week3-music-ai-live-desktop.png) | [View](screenshots/week3-music-ai-live-mobile.png) |

All were captured on 2026-12-02 with original CSS artwork. The first five families also include tablet captures. Fixtures remain separately labeled. Final tests, security review and hosted CI are documented in the release record.

## Week 2 research

Explicit book research now runs through a durable PostgreSQL job queue and publishes immutable, source-linked reports. Facts-only mode works without credentials. Optional Groq organization selects eligible evidence IDs; Java owns facts and citations. No generated summaries, quotations, themes or audience recommendations are fabricated from metadata.

Use **Research this book** on book details; a completed report is shareable at `/reports/{id}`. **Try eligible AI organization** explicitly requests enrichment; it can honestly fall back to facts-only. No page view triggers inference. Optional Wikidata requires an exact external-ID match and defaults off.

AI is disabled by default. For live use, the owner must confirm a free-only Groq organization and privately configure `GROQ_API_KEY`, `AI_FREE_ONLY_CONFIRMED=true` and `AI_ENABLED=true` in ignored `.env`. The owner supplied this confirmation and configuration for the bounded acceptance below. No paid fallback, account upgrade or payment configuration is supported. Do not paste keys in chat or commit them. `RESEARCH_WIKIDATA_ENABLED=true` enables optional contextual retrieval. Preserve the existing Open Library contact.

Status: **Week 2 complete and fully verified for the constrained evidence-selection architecture**, as of **2026-12-02**. The bounded live campaign made two Groq inference requests: one validated abstention and one successful AI-organized publication. No literary accuracy score or comprehensive model-quality claim is made. Post-live checks passed: **101 backend unit/provider tests, 31 PostgreSQL integration tests, 13 frontend tests and 24 browser tests**, plus formatting and repository checks.

Model `openai/gpt-oss-20b` selected four eligible contextual/classification records for Fantastic Mr Fox; all 17 report fields retain their original source values. Actual provider-reported campaign usage: **2063 input + 895 output = 2958 total tokens**. Report reload and explicit cached enrichment caused no additional reservation or generation. Three real books were prepared with exact-ID eligible evidence. See [release readiness](RELEASE_READINESS.md) for the complete results and final checks.

![Genuine live AI-organized report](screenshots/research-ai-live-desktop.png)

Captured from the normal application on **2026-12-02**, using a real Groq selection, source-supported metadata and original CSS artwork. [Live AI mobile](screenshots/research-ai-live-mobile.png). The model organizes approved evidence; it does not write book summaries or literary analysis. The earlier facts-only capture follows.

![Live source-supported research report](screenshots/research-live-desktop.png)

Actual application capture: live-source metadata and CC0 Wikidata statements, original CSS artwork, facts-only mode. [Mobile](screenshots/research-live-mobile.png), [tablet](screenshots/research-live-tablet.png). [Synthetic research fixture](screenshots/research-fixture-desktop.png) is separately labeled.

Week 2 verification status is recorded in [release readiness](RELEASE_READINESS.md). The historical Week 1 evidence follows.

## Verified Week 1 baseline

**Week 1 is complete and fully verified** as of **2026-11-29**: title, author, combined title/author and ISBN searches passed through Java. Real book selection, persisted provenance and repeated-selection identity were verified. Hosted CI run [46251055306](https://github.com/Aqyn97/ShapShan-AI/actions/runs/46251055306) passed. Final verification evidence and any newer CI status are recorded in [release readiness](RELEASE_READINESS.md). No production deployment is claimed.

Implemented:

- Title, author and ISBN-10/13 discovery through a real Java Open Library adapter, including combined title/author queries.
- Explicit candidate selection, exact work/edition/author identity and stable UUID canonical records.
- PostgreSQL uniqueness, atomic conflict handling, ordered contributor locks and transactional provenance. Repeated/concurrent selection reuses canonical works.
- Checksum validation, ISBN-10 → equivalent ISBN-13 normalization, separate edition ownership and conflict rollback.
- Visible source records and normalized field evidence, including missing metadata indicators.
- Bounded/coalesced provider caches, one request/second provider pacing, size/time limits, Retry-After pauses and understandable failures.
- Responsive premium dark React website, semantic controls, keyboard access and loading/empty/error states.
- Deterministic backend, PostgreSQL, frontend and full-stack browser tests; read-only GitHub Actions workflow.

Music is implemented in Week 3. Free-text AI interpretations remain outside the approved capability. Optional evidence organization is implemented; there is no authentication, payment integration or paid fallback.

![Running ShapShan AI homepage](screenshots/homepage.png)

Actual local application screenshot, captured with Playwright. Artwork is original CSS, not third-party book covers.

## Architecture

```text
React / TypeScript / Vite
  └─ same-origin /api → Java 21 / Spring Boot 4.1.3
                         ├─ Open Library / MusicBrainz: bounded RestClient + Caffeine
                         └─ PostgreSQL 17.12: Flyway + JPA reads / atomic JDBC writes
```

A modular monolith organized by feature. Provider fetching completes before transactional canonical persistence. Facts and evidence commit together. Research collection and optional inference also run outside transactions; PostgreSQL owns the durable queue, quota reservations and immutable report cache. No title-based identity merging.

Frontend: React 19, strict TypeScript 5.9, React Router, TanStack Query, Lucide. Backend: MVC, Validation, Jackson 3, Data JPA/JDBC, Flyway, Caffeine, Actuator, Springdoc. Testing: JUnit, MockWebServer, Testcontainers 2, Vitest, Testing Library, Playwright and axe.

## Run locally

Requires Java 21, Docker Desktop, Python 3.11+, Node **24.22.1** (see `.nvmrc`) and npm. Maven Wrapper downloads Maven 3.9.12 automatically. Maven dependencies, npm packages, PostgreSQL/Testcontainers images and Chromium require first-run internet downloads. The lightweight topology uses a single database container plus host Java/Vite processes.

From the repository root:

```bash
nvm install
nvm use
cp .env.example .env
# Edit .env: choose a local POSTGRES_PASSWORD and your real operator contact email (also reused privately for MusicBrainz).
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
(cd frontend && npm run typecheck && npm run lint && npm run format:check && npm test && npm run build)
python3 scripts/e2e.py
python3 scripts/check-wrapper.py
python3 scripts/check-repository.py
git diff --check
```

The browser harness starts the actual Java backend and a disposable PostgreSQL container against a **synthetic Open Library- and MusicBrainz-shaped HTTP server**. It cleans up only its own processes/container. Ports 8081, 5173, 55433 and 18082 must be free. Browser cases explicitly identify the one API-mocked failure test; other service journeys use the actual backend/database. Normal CI never calls live Open Library, MusicBrainz or AI services.

For opt-in live verification, start the normal stack with a real contact configured, then run:

```bash
python3 scripts/live-smoke.py
python3 scripts/live-music-smoke.py --recording e83bc6ba-eff9-412c-8c11-5153672f25e7
(cd frontend && node scripts/live-music-verification.mjs)
(cd frontend && npm run verify:live)
(cd frontend && node scripts/live-research-verification.mjs)
# After a real AI-organized report is audited into ignored .local/final-live-inference.json:
(cd frontend && node scripts/live-ai-verification.mjs)
```

The first command performs three controlled title/author/ISBN searches through Java. The second selects the real Fantastic Mr. Fox ISBN edition through the UI, checks source-supported persistence, repeats selection, runs desktop/mobile accessibility scans and captures live screenshots. The research command explicitly requests a facts-only report and captures desktop/tablet/mobile evidence. The final AI browser check requires an already audited real AI-organized report; it verifies reload, keyboard access, desktop/mobile axe and one explicit cached enrichment without requesting fresh generation. These are opt-in release checks, never executed by CI. Its factual run summary stays in ignored `.local/`; the operator contact remains exclusively in ignored `.env`. Stop the normal stack before running `scripts/verify.sh`, whose disposable harness needs the same application ports.

Production build, without deployment: `./scripts/build.sh`. Outputs are `backend/target/shapshan-api-0.1.0.jar` and `frontend/dist`. Future hosting requires an HTTPS same-origin reverse proxy, SPA history fallback, frontend security headers, trusted proxy design and network egress restrictions.

## Evidence in the UI

![Real Open Library metadata and provenance](screenshots/book-live.png)

Genuine local full-stack screenshot using live Open Library metadata stored on **2026-11-29** and reverified through the live application on **2026-12-01**. Work `OL45804W` and edition `OL7353617M` remain distinct; the missing work publication date is labeled explicitly. All artwork is original CSS. Also captured: [live search](screenshots/search-live.png), [mobile details](screenshots/book-live-mobile.png). The earlier [synthetic fixture screenshot](screenshots/book-fixture.png) remains clearly identified for deterministic test reference.

Open Library is a community catalog. Metadata is **source-supported**, not independently verified. Work dates may be absent even when search indexes have a first-publication year; the UI preserves that distinction. Only structured bibliographic facts are retained. No descriptions, covers, full book texts or lyrics are displayed or retained. Unrelated fields in upstream records are discarded.

## Limits and next milestone

Open Library and MusicBrainz caches and provider pacing are single-instance. Research admission, worker limits, leases and quotas persist in PostgreSQL. Canonical data remains a source snapshot; reports have immutable versions. ISBN lookup follows the provider's selected edition rather than enumerating all duplicate ISBN catalogue records. No artwork rights are assumed. Optional AI only orders eligible evidence; MusicBrainz core metadata and scoped credits share the research pipeline. The operator must configure the Open Library contact and review registration/policy before regular public operation. There is no public deployment or project open-source license grant.

Week 2 live acceptance passed for bounded evidence selection on the owner-confirmed Free plan. Human literary evaluation and broader model-quality testing remain outstanding. Week 3 extends the verified foundation; see its current acceptance record above.

See [architecture](ARCHITECTURE.md), [decisions](DECISIONS.md), [API](API.md), [database](DATABASE.md), [provider policy](DATA_PROVIDERS.md), [threat model](THREAT_MODEL.md), [roadmap](ROADMAP.md), [release readiness](RELEASE_READINESS.md) and [third-party notices](../THIRD_PARTY_NOTICES.md).
