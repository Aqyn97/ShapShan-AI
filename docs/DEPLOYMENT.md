# Deployment candidate — 2026-12-04

Owner account setup, provider single-IP clarification, exact initial AI-disabled settings and public acceptance steps are now in [PUBLIC_RELEASE_PREPARATION.md](PUBLIC_RELEASE_PREPARATION.md).

Status: locally verified package; no public deployment, hosting account or public URL. No spending, payment attachment or legal acceptance occurred.

## Topology

```mermaid
flowchart TB
  User[Browser] --> Edge[Owner-approved HTTPS edge]
  Edge --> App["One non-root Java service<br/>Compiled React + API"]
  App --> DB[("Separate managed PostgreSQL<br/>verified TLS / durable storage")]
  App --> Providers[Enabled allowlisted providers]
  App --> Groq[Optional confirmed Free organization]
```

Use one active service instance initially. PostgreSQL coordinates provider request starts and pauses across overlapping processes, and research/quota concurrency is tested against shared PostgreSQL. Full multi-instance production capacity, arbitrary rolling topology and proxy client identification have not been certified.

## Image and local reproduction

Acceptance-audit update (2026-12-14): the runtime also pins `sqlite-libs=3.54.1-r0`, replacing the inherited vulnerable package. This OS-library maintenance does not introduce SQLite persistence; PostgreSQL remains authoritative. See [FINAL_ACCEPTANCE_AUDIT.md](FINAL_ACCEPTANCE_AUDIT.md) for the new advisory and verification scope; the December 4 observations below remain historical.

`docker build -t shapshan-ai:1.0.0-rc.1 .` uses digest-pinned Node/Java bases, locked npm dependencies and Maven unit tests. The runtime also pins December 4 vendor security fixes for BusyBox, OpenSSL, Expat and zlib (same versions verified in official aarch64/x86_64 indexes); unavailable pins fail the build rather than silently falling back to vulnerable packages. Refresh pins deliberately and repeat scans plus production checks. It packages compiled React inside the executable Spring application, then runs UID/GID 10001 with a bounded JVM (256 MiB heap, 160 MiB metaspace, 64 MiB code cache, 512 KiB thread stacks). Docker context excludes `.env`, `.local`, credentials, build output and database dumps.

`scripts/production-check.py` builds no public service. It creates unique disposable containers/network/certificate volume, generated private local test credentials, trusted local HTTPS and hostname-verified PostgreSQL TLS. It checks insecure URL rejection before Hikari starts, SPA routes, JSON API errors, immutable asset caching, source-supported demo reports, no inference, axe, restart and report identity persistence, then removes only its owned resources. The preserved development database is never used.

`infra/production/compose.yml` is an optional loopback-only reproduction with a **separate private** `RELEASE_ENV_FILE`; it provisions no database. Its mapping expects `PORT=8080`. Choose `RELEASE_PORT` only for the host port. Mount a read-only CA file if using `sslrootcert`; do not put it or environment configuration in the image. The root is read-only, all capabilities are dropped, temporary space and process count are bounded, and memory is limited to 512 MiB. Light local checks at that ceiling do not establish hosted capacity at 0.1 CPU or real provider concurrency.

## Private environment contract

| Setting | Production requirement |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | Image selects `prod`; never combine `test` or `fixture` |
| `DATABASE_JDBC_URL` | `jdbc:postgresql://HOST:5432/DB?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory` for JVM trusted CAs, or a mounted `sslrootcert` |
| `DATABASE_USERNAME`, `DATABASE_PASSWORD` | Separate least-privilege deployment role; strong private password, at least 12 characters; no URL credentials |
| `PRIVATE_DATABASE_CONFIRMED` | `true` only after checking this is a separate deployment database |
| `APP_PUBLIC_ORIGIN` | Exact approved `https://HOST` origin; no path/query/userinfo |
| `PORT` | Hosting-assigned port, default 8080; local compose expects 8080 |
| `OPEN_LIBRARY_ENABLED`, `MUSICBRAINZ_ENABLED` | Off by default; enable after provider/account policy review |
| `OPEN_LIBRARY_USER_AGENT` | Real operator identification in hosting secrets, never public documentation; optional private `MUSICBRAINZ_USER_AGENT` override |
| `RESEARCH_WIKIDATA_ENABLED` | Off by default; reviewed exact-identity context only |
| `AI_ENABLED`, `AI_FREE_ONLY_CONFIRMED`, `GROQ_API_KEY` | AI off by default. All private prerequisites plus explicit owner Free confirmation required; no paid fallback |
| `DEMO_SEED_ENABLED` | Optional `true` imports only the two reviewed public snapshot files; never a development dump |

Hikari maximum five/minimum one, connection timeout 10s, JDBC connect 5s/login 10s/socket 15s; Hibernate validates and Flyway alone migrates. `/api/v1/health` is the public minimal health endpoint. Default image health probes internal HTTP on `${PORT}`; Java-terminated HTTPS needs an appropriate internal HTTPS health override as used in the verification harness.

Production rejects insecure DB TLS, arbitrary SSL factories, duplicate URL options, URL credentials, placeholder secrets, unsafe origins, fixture profiles and AI without private prerequisites before datasource initialization. HSTS, CSP, frame denial, nosniff, permissions and no-referrer headers are set; hashed assets are immutable, API/HTML responses no-store. TLS termination must be verified at the real edge. Forwarded headers remain untrusted (`none`): direct proxy addresses share guest quotas until a separate documented trust-boundary review. Do not enable arbitrary forwarded IP handling to improve throughput.

## $0 candidate and owner gate

Candidate, **not provisioned or guaranteed**: Render Free web service + separate Neon Free PostgreSQL. Official terms/quotas checked December 3–4, 2026; verify the owner's actual account before creation.

- [Render Free](https://render.com/docs/free): 512 MiB/0.1 CPU, 750 free instance hours per workspace/month, idle sleep after 15 minutes and cold starts, ephemeral filesystem, no persistent disks; free Render PostgreSQL expires after 30 days, so it is unsuitable for this durable demonstration.
- [Render outbound bandwidth](https://render.com/docs/outbound-bandwidth) and [FAQ](https://render.com/docs/faq): Hobby includes 5 GB. With no payment method, quota exhaustion can suspend services/builds; a payment method can permit billed overages. Do not attach one or upgrade. Confirm current build-minute and workspace limits in the owner's account. No artificial keep-alives.
- [Neon pricing](https://neon.com/pricing) and [current plan/quota table](https://neon.com/docs/introduction/plans): $0/no card or time limit, 100 CU-hours/month/project, 1 GB/project and 20 GB total free storage, 5 GB transfer/project, 5-minute idle scale-to-zero. Exhaustion can suspend compute/deny writes; that is an availability limit, not unlimited storage or a backup promise. Region, live quota and recovery options need account confirmation.
- [pgJDBC TLS](https://jdbc.postgresql.org/documentation/ssl/): require hostname/certificate verification; `require` alone is insufficient. No nonvalidating SSL factory.

Before public creation the owner must authorize deployment, choose/approve region and account/terms, confirm $0 limits without a payment method/paid overages, provider identification/registration and non-commercial compatibility, permissions/privacy, separate database, recovery copies and tested HTTPS/proxy behavior. Open Library registration and MusicBrainz non-commercial use must be resolved for the actual service. No stable release tag before those gates and independent human review.

After authorization, deploy only the reviewed image to a separate database, configure secrets privately, then externally verify HTTPS, health, browser routes, Books/Music, exact identity reuse, source inspection, restart persistence, cost limits and no private data. Do not point a public service at the owner's development database.

## Recheck runtime OS advisories

December 4 local arm64 scan used checksum-verified [Trivy 0.77.0](https://github.com/aquasecurity/trivy/releases/tag/v0.77.0), its current vulnerability database and `trivy image --image-src docker --scanners vuln --pkg-types os --exit-code 1 shapshan-ai:1.0.0-rc.1`. Match the local Docker socket when needed. All severities were inspected: seven unique high/medium advisories were patched, final 73-package runtime OS scan had no known findings. Both architecture package versions were checked against [official Alpine indexes](https://dl-cdn.alpinelinux.org/alpine/v3.24/main/) and [Alpine security data](https://secdb.alpinelinux.org/v3.24/main.json). This scope excludes builder/database images and does not establish zero vulnerabilities or replace ongoing updates/Java advisory review. No scanner account or global installation was required.
