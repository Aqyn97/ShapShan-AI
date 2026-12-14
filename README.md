# ShapShan AI

[![Application verification](https://github.com/Aqyn97/ShapShan-AI/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Aqyn97/ShapShan-AI/actions/workflows/ci.yml)

**Understand more. Search less.**

Discover books and recordings, select their exact identities, and read concise, source-linked reports. ShapShan combines bibliographic facts, scoped music credits and a small reviewed contextual library. Guest access needs no account.

**1.0.0-rc.1 · verified local release candidate.** No public deployment or public URL. Independent human semantic review remains pending. [Verification and limitations](docs/RELEASE_READINESS.md).

![ShapShan homepage](docs/screenshots/week4-home-release-desktop.png)

- Books: title, author and ISBN discovery; distinct works and editions.
- Music: title/artist discovery; exact recordings, compositions, sampled releases and scoped credits.
- Reports: quick understanding, essential information, documented context, labeled editorial suggestions, sources and explicit missing information.
- Optional AI organizes eligible evidence IDs. Java preserves factual values; facts-only reports work without credentials.
- Previously retrieved demo reports stay readable when providers are unavailable. Opening a report never requests inference.
- Private category-only feedback supports operator correction review.

| Books | Music |
| --- | --- |
| ![Book report](docs/screenshots/week4-book-release-desktop.png) | ![Recording report](docs/screenshots/week4-music-release-desktop.png) |

These genuine screenshots use the production Java image and isolated PostgreSQL with reviewed, previously retrieved public metadata. They show facts-only reports, not fabricated AI output. All visual artwork is original CSS/SVG; no third-party covers or audio are included.

```mermaid
flowchart LR
  Browser[React / TypeScript] --> Java["Java 21 modular monolith<br/>Compiled website + Spring API"]
  Java --> PG[("PostgreSQL<br/>Canonical identities / durable jobs<br/>immutable reports / quota ledger")]
  Java --> Sources["Open Library / MusicBrainz<br/>optional Wikidata"]
  Java --> AI["Optional Groq Free<br/>evidence IDs only"]
```

Java 21 · Spring Boot 4.1.3 · PostgreSQL 17.12 · Flyway · React 19 · TypeScript · Vite · TanStack Query · Docker · GitHub Actions.

The engineering focus is exact identity and safe publication: PostgreSQL uniqueness, idempotent admission, atomic queue acquisition, leases and fence checks, cross-content foreign keys, immutable snapshots, persistent provider pauses and one shared free-only AI ledger. Provider requests happen outside database transactions. [Architecture and diagrams](docs/ARCHITECTURE.md).

For a technical review:

- Exact provider IDs and database constraints keep works, editions and recordings distinct under concurrent selection.
- Durable jobs recover expired leases; publication rechecks ownership and expiry before committing immutable reports.
- Field-level evidence and composite foreign keys preserve attribution and prevent cross-content claims.
- Optional AI selects eligible evidence IDs under persistent quotas; facts-only reports require no credentials.
- Disposable PostgreSQL, browser journeys, axe scans and a separate HTTPS/TLS container harness verify the complete application.

[Final acceptance audit (2026-12-14)](docs/FINAL_ACCEPTANCE_AUDIT.md) · [Interview guide and exercises](docs/INTERVIEW_GUIDE.md).

AI selects and orders approved contextual units; it does not generate literary analysis, song meaning, mood, source URLs or unrestricted prose. Open Library metadata is excluded from inference. The original contextual library covers **10 books and 2 recordings**; most catalog items still have facts and explicit missing context. Source attribution is not independent factual verification. [AI design](docs/AI_PIPELINE.md) · [Evaluation](docs/AI_EVALUATION.md).

## Run locally

Install Java 21, Docker Desktop, Python 3.11+ and the Node version in `.nvmrc`.

```sh
cp .env.example .env
chmod 600 .env
# Privately set a local database password and your real provider contact in .env.
cd frontend
npm ci
npx playwright install chromium
cd ..
./scripts/dev.sh
```

Open `http://127.0.0.1:5173`. AI and optional Wikidata are off in repository defaults. Do not paste credentials into chat or commit environment files. Ctrl-C stops the owned Java/Vite processes; stop only the project database with `docker compose --env-file .env -f infra/compose.yml stop db`. Its volume is preserved.

## Verify

```sh
./scripts/verify.sh
# Optional controlled fixture benchmark; never live-provider load testing:
python3 scripts/e2e.py --performance
# Separate production image / HTTPS / verified PostgreSQL TLS check:
docker build -t shapshan-ai:1.0.0-rc.1 .
python3 scripts/production-check.py
```

Normal checks use deterministic upstream fixtures and disposable real PostgreSQL. They cover backend, migrations/concurrency, type checking, ESLint, formatting, Vitest, build, actual full-stack browser journeys, axe and repository policy. Production checks separately verify compiled routes, non-root startup, TLS, demo persistence and restart. Actual counts, measurements and hosted CI are in [release readiness](docs/RELEASE_READINESS.md).

## Operations and boundaries

The production package uses one HTTPS origin and a separate verified-TLS PostgreSQL database. Providers and AI are disabled by default in production. No account, hosting plan, public service, paid fallback or visibility change has been created. Public deployment requires owner authorization, provider compliance, account/terms decisions, a verified cost ceiling and external HTTPS checks. Free-tier memory and local test results are not production capacity guarantees.

[Public release preparation](docs/PUBLIC_RELEASE_PREPARATION.md) · [Deployment](docs/DEPLOYMENT.md) · [Operations and recovery](docs/OPERATIONS.md) · [API](docs/API.md) · [Database](docs/DATABASE.md) · [Provider rights](docs/DATA_PROVIDERS.md) · [Security](SECURITY.md) · [Threat model](docs/THREAT_MODEL.md) · [Portfolio](docs/PORTFOLIO.md) · [Release notes](docs/RELEASE_NOTES_1.0.0-rc.1.md) · [Milestone history](docs/VERIFICATION_HISTORY.md).

Built by **Tulegen Yerassyl**, SDU University, Kazakhstan. This repository includes agent-assisted engineering; no claim of solely handwritten implementation or independent human approval is made.

The repository is public (confirmed through GitHub on 2026-12-14) and **no project license has been granted**. Public source visibility does not imply a public application deployment or an open-source license. Third-party notices remain applicable, including Maven Wrapper notices. License selection and public deployment require owner approval.
