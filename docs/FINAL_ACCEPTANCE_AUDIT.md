# Final portfolio acceptance audit — 2026-12-14

## Executive assessment

ShapShan AI is suitable to present as an **agent-assisted Junior Java Backend portfolio project**, with substantial automated evidence for relational integrity, provider boundaries and durable processing. It remains **1.0.0-rc.1**, with no verified public application URL, independent human semantic approval, production capacity claim or project license grant. Public GitHub visibility was observed through the connected GitHub API; this audit did not change visibility.

This is a separate agent review of an established implementation, not an independent human review or certification. No confirmed Critical or High application-code defect was found in the inspected paths. Fresh scanning did confirm High/Medium/Low advisories in an inherited runtime OS library; that package was patched. A Medium documentation inconsistency and a Low development-dependency advisory were also corrected. No API, schema, runtime feature, authentication or provider configuration was changed.

## Baseline and audit boundaries

Initial working tree: clean. Branch: `main`. Remote: `https://github.com/Aqyn97/ShapShan-AI.git`. Local HEAD and `git ls-remote origin refs/heads/main` both identified `6da1dd4647d8619a43c8f98751916506835ae7b7`. Recent history covered release preparation, provider timeout isolation, image advisory fixes, Week 4 release work and prior Books/Music acceptance. History was preserved.

GitHub reported public visibility and default branch `main`. Baseline [Actions run 47372178080](https://github.com/Aqyn97/ShapShan-AI/actions/runs/47372178080) completed successfully; its verify job included backend/PostgreSQL, locked frontend, browser/accessibility and production image/HTTPS/TLS steps. The diagnostic upload step was correctly skipped on success. This is baseline evidence, not a claim about a later commit. Final publication SHA and its actual hosted outcome are reported after push in the audit handoff, avoiding a self-referential hash in this file.

Initial inspection was read-only with respect to tracked project files. Remediation began after reviewing instructions, Git identity, build/CI/configuration, feature/store/provider/security paths, migrations, existing regression tests and current release/provider/operations documentation. No development database was started, migrated, queried, reset or exported. Tests created their own disposable PostgreSQL resources. The production harness regenerates tracked report screenshots; those harness-only changes were restored from baseline bytes and are excluded from this patch.

## Confirmed findings

| Severity | Evidence and practical impact | Correction |
| --- | --- | --- |
| High / Medium / Low dependency exposure | `Dockerfile` inherited `sqlite-libs` 3.53.4-r0. Fresh Trivy OS scanning reported three High advisories (CVE-2026-119373, CVE-2026-119374, CVE-2026-119379), six Medium (CVE-2026-119371, CVE-2026-119372, CVE-2026-119375, CVE-2026-119376, CVE-2026-119378, CVE-2026-119591) and one Low (CVE-2026-119377). This is confirmed vulnerable package presence, not a demonstrated exploit through this PostgreSQL application's endpoints. | Add only `sqlite-libs=3.54.1-r0` to the existing exact security package pins. Fixed package availability was verified in official Alpine [aarch64](https://dl-cdn.alpinelinux.org/alpine/v3.24/main/aarch64/) and [x86_64](https://dl-cdn.alpinelinux.org/alpine/v3.24/main/x86_64/) indexes; consult [vendor security data](https://secdb.alpinelinux.org/v3.24/main.json). Rebuild, rescan and rerun the production harness. |
| Medium | `README.md` and `CONTRIBUTING.md` called the repository private; GitHub's repository API reported public. The dated preparation/audit documents could also be read as current status. Recruiters received contradictory access/release information. | Correct current statements and preface historical preparation records with an explicit dated current-state note. Preserve the no-license/no-public-application distinctions. |
| Low | `frontend/package-lock.json` resolved development-only `minimatch` 11.0.9 through ESLint tooling. Fresh `npm audit --json` reported [GHSA-3924-r96c-gp9w](https://github.com/advisories/GHSA-3924-r96c-gp9w), shared matcher cache poisoning when untrusted options reach the matcher. `npm explain minimatch` confirmed the development dependency path; runtime-only audit was clean. No remotely exploitable application path was demonstrated. | Update only that existing lock entry, resolved URL and integrity to compatible 11.0.13. No direct dependency, production bundle contract or runtime feature change. Reinstall from lock and rerun verification. |
| Optional presentation improvement (requested) | README lacked a CI badge and the requested standalone implementation-specific interview guide. Existing `docs/PORTFOLIO.md` had useful introductions and decisions but no twenty-question guide or five independent exercises. This slowed recruiter navigation and independent interview preparation. | Add workflow badge, five concrete engineering points, audit links and `docs/INTERVIEW_GUIDE.md`; retain prior portfolio material. |

No Critical finding or application-level exploit was confirmed. Missing public hosting, private-data authorization, large-scale certification and broader contextual coverage are known scope limits or future decisions, not newly invented defects. No optional architecture rewrite or speculative feature was implemented.

## Implementation and infrastructure review

| Area | Inspected evidence and conclusion |
| --- | --- |
| Stack/version inventory | Java 21; Maven Wrapper 3.9.12; Spring Boot 4.1.3; springdoc 3.2.1; PostgreSQL image 17.12-alpine; Node 24.22.1; React/React DOM 19.3.1; TypeScript 5.9.3; Vite 8.4.0; Vitest 5.1.2; Playwright 1.65.1. See `backend/pom.xml`, wrapper properties, `.nvmrc`, frontend manifest/lock and Compose. Spring Boot manages most Java transitive versions; 103 runtime coordinates were resolved for advisory checking. |
| Architecture | Package-by-feature Spring modular monolith, compiled same-origin React production website, PostgreSQL persistence. Constructor injection and explicit DTOs; JPA content reads and JDBC integrity-sensitive operations. No microservices, broker, Lombok or H2 introduced. See `docs/ARCHITECTURE.md`, `ContentCatalog`, stores and controllers. |
| Schema/migrations | Flyway V1 Books, V2 research, V3 Music, V4 release operations. Hibernate validates; open-in-view disabled. Exact-ID uniqueness, immutable history triggers and composite content/snapshot/claim FKs remain intact. `UpgradeIT` exercises populated upgrades. See `docs/DATABASE.md` and all four migration files. |
| HTTP/API | Bounded Book/Music search, exact-ID resolve, content/source reads, research admission/status, report/source/understanding reads, private category feedback, demo listing and DB health. UUID/Bean Validation, explicit DTOs, safe Problem Details and Retry-After; no public ownership/admin mutation routes. See `docs/API.md`, controller classes, `SearchRequest`, `MusicQuery`, `ApiErrors`. |
| Authentication/authorization | Guest-only by design; no account/login/session or per-user private resource ownership. Reports are intentionally readable by UUID. Feedback has no public read/update/delete. Operator withdrawal remains private SQL. Adding private content would require a separately designed authorization contract. |
| Injection/browser controls | Parameterized JDBC for request values, React escaped text, no raw HTML rendering, constrained source destinations. Bounded JSON/custom guest header, no enabled CORS, production Origin check, restrictive CSP, frame denial, no-referrer/nosniff. `GuestSecurityFilterTest`, production settings tests and browser harness cover inspected controls; no complete penetration-test claim. |
| Identity/rollback/concurrency | `CatalogStore`/`MusicStore` use unique provider keys and ON CONFLICT, canonical row locks, sorted shared contributor insertion and atomic evidence writes. No title-based identity merge. `CatalogIT`, `MusicIT`, `ResearchIT` cover duplicate resolution, conflicting scope and rollback. |
| Research publication | `ResearchStore` serializes admission, acquires SKIP LOCKED jobs, uses bounded leases/attempts and rechecks worker/fence/expiry at the end of atomic publication. Composite FKs reject foreign evidence; old reports stay immutable. Existing tests explicitly cover stale workers and expiry during publication. |
| Inference/provenance | `EvidenceEligibility` excludes Open Library inference and requires eligible policies/categories; `AiSelectionValidator` rejects foreign/duplicate/malformed selection. `AiQuota` persists reservations and refuses reuse, including UNKNOWN. Fixture AI remains `@Profile("fixture")`; production rejects fixture/test combinations. No live model call was made by this audit. |
| Providers/resource limits | Allowlisted origins, bounded identifiers/search/payload/depth/timeouts, restricted redirects, concurrency semaphores and caches. `ProviderCoordinator` commits pacing/pause decisions before waits/network and rejects admission within an active transaction. Provider failures stay distinct from empty results. Per-provider pause and restart regressions exist. |
| Query efficiency | Explicit bounded details queries avoid lazy relation fan-out; Music uses five bounded queries. Snapshot/claim/contributor write loops are bounded but not proof of optimal performance. Queue, unique identity, client/time and feedback indexes exist. No measured query defect justified an index migration or new abstraction. |
| Errors/logging/operations | Safe public failures do not expose SQL/provider payloads/credentials. Inspected logs use event/type/identity/count categories rather than submitted queries or IP values. Minimal public DB health; Actuator exposes health only, no detailed public metrics. `OPERATIONS.md` documents private diagnostics, withdrawal and recovery. Hosting-layer logging remains unverified. |
| Dependencies/dead code | Locked frontend dependencies and BOM-managed Java inventory reviewed; no demonstrated unused production dependency warranted removal. springdoc is intentional optional local JSON documentation; Actuator/Micrometer support health/internal metrics. Static inspection is not proof that all code paths execute. Current advisory scopes are recorded below. |
| Docker/reproducibility | Digest-pinned multistage Node/Java bases, locked npm install, pinned runtime OS fixes, non-root UID/GID 10001, health check, excluded secrets/build/database inputs. Compose keeps loopback DB binding and development volume. Production harness adds read-only root, dropped capabilities, bounded memory/processes and verified TLS. Maven resolves fixed releases via wrapper/BOM; this is recipe reproducibility, not a bit-for-bit build guarantee. |
| CI/deployment | `ci.yml` uses SHA-pinned actions, contents:read, nonpersisted checkout credentials, bounded timeout/concurrency and full local-equivalent verification. No deployment workflow or provisioned hosting was created. Managed production requires separate verified-TLS PostgreSQL and owner-approved HTTPS/configuration. |
| Documentation/recruiter path | Existing genuine screenshots, exact identity explanation, setup commands, limitations, security/provider/recovery docs and AI-assistance disclosure retained. Current visibility corrected, workflow badge added, detailed guide linked. The badge tracks main and is not an uptime/semantic-quality badge. |

## Verification record

All dates below are **2026-12-14**, Asia/Almaty. Logs and scanner JSON were kept in temporary/ignored local paths, not Git. Counts describe one final execution per category; repeated runs and the Docker build's unit tests are not added together.

### Required application pipeline

`./scripts/verify.sh` passed before remediation. It was run again after the minimatch patch with Node explicitly set to the `.nvmrc` version:

```sh
export PATH="$HOME/.nvm/versions/node/v24.22.1/bin:$PATH"
./scripts/verify.sh
```

This invokes backend `./mvnw -B -ntp verify`, frontend `npm ci --no-fund`, `npm run typecheck`, `npm run lint`, `npm run format:check`, `npm test`, `npm run build`, `python3 scripts/e2e.py`, wrapper/repository checks and `git diff --check`. Final result: **PASS**, exit 0. No required stage was skipped.

Final observed category counts: 194 backend unit/provider/evaluation cases, 52 actual PostgreSQL integration tests, 24 frontend tests and 45 browser tests across desktop/mobile/tablet. The 80 synthetic contract cases are included in backend counts. Browser journeys use real Java/PostgreSQL with synthetic upstream, including explicitly labeled fixture AI; these are not fresh live-provider/inference observations.

### Production image, HTTPS/TLS and accessibility

`docker build -t shapshan-ai:1.0.0-rc.1 .` and `python3 scripts/production-check.py` passed before the development-tool lock patch; both were repeated against the final image and **passed**, exit 0. The harness checks non-root startup, insecure DB TLS rejection before connection, verified PostgreSQL TLS, local trusted HTTPS, security headers, static/report routes, dependency notice availability, two facts-only prepared reports, zero AI reservations and unchanged reports after restart. Six Book/Music viewport axe scans had zero detected violations. These are local automated checks, not external hosting/manual accessibility/capacity certification.

### Dependency and repository checks

- Initial `npm audit --json`: one Low development-only minimatch advisory; `npm audit --omit=dev --json`: zero known runtime advisories. The lock-only update and final `npm audit --json` after reinstall both reported zero known advisories.
- Backend `./mvnw -B -ntp dependency:list -DincludeScope=runtime -DoutputFile=...` resolved 103 runtime coordinates. `POST https://api.osv.dev/v1/querybatch` via certificate-verifying curl returned 103 results with no reported vulnerability entries. This is advisory-database coverage, not a security guarantee.
- Official Trivy 0.77.0 macOS ARM64 archive was downloaded to a temporary directory and verified against the official release SHA-256 checksum. The initial scan exited 1 for the SQLite findings above. The rebuilt image scan exited 0: **73 runtime OS packages, zero reported advisories at all severities**. Command: `DOCKER_HOST=unix:///Users/yeraassyltl/.docker/run/docker.sock /tmp/shapshan-final-scanner/trivy image --cache-dir /tmp/shapshan-final-scanner/cache --image-src docker --scanners vuln --pkg-types os --format json --output /tmp/shapshan-final-image-fixed-advisories.json --exit-code 1 shapshan-ai:1.0.0-rc.1`. Builder/database images, every other architecture and unrestricted binary ecosystems are outside this scan scope.
- Wrapper, repository credential/artifact pattern and whitespace checks passed on the final diff. A separate scan of **415** locally available reachable Git blob/commit objects compared credential patterns and configured private values in memory without printing secrets: zero matches. Binary text scanning is not fresh screenshot OCR, and cannot prove the absence of every secret or personally identifying detail.

### Failed attempts and environmental limits

The initial sandboxed `./scripts/verify.sh` failed in unit fixtures because local socket binding was forbidden: 194 attempted, 65 errors, no assertion failures, zero skipped; integration/frontend/browser stages were not reached in that attempt. The required tests were not weakened. An authorized run with local socket/Docker access passed. `open -a Docker` initially failed to locate the application; opening installed `/Applications/Docker.app` succeeded. Python's public OSV request failed certificate validation because of its local trust setup; the retry used curl's trusted certificates, without disabling TLS verification.

The first elevated shell selected Node 25.7.0 and npm emitted engine warnings, although its tests passed. The final pipeline explicitly selects required Node 24.22.1; no supported-runtime claim relies on that first shell. Mockito emitted a future-JDK dynamic-agent warning under Java 21; no failures were suppressed. Optional performance/load and live-provider/inference campaigns were not repeated: no runtime algorithm change required them, and live calls need separate provider/Free-only prerequisites. Prior live, restore and screenshot evidence remains dated in existing release documents.

## Changed files and scope

`README.md`, `CONTRIBUTING.md`, `SECURITY.md`, `Dockerfile`, `docs/DEPLOYMENT.md`, `docs/PORTFOLIO.md`, `docs/PUBLIC_REPOSITORY_AUDIT.md`, `docs/PUBLIC_RELEASE_PREPARATION.md`, this audit, `docs/INTERVIEW_GUIDE.md`, and the single development dependency entry in `frontend/package-lock.json`. No migration, Java/React production source, provider setting, license file, workflow, volume or environment file was changed. The interview guide includes introductions, architecture/request/data/security/concurrency walkthroughs, three tradeoffs, twenty answered questions with source references and five independent exercises.

## Remaining limitations and exact deployment prerequisites

Human semantic usefulness/accuracy review is pending; the contextual library covers ten books and two recordings. Public URLs, provider availability, hosted proxy/client identity and capacity are unverified. Source attribution does not independently verify facts. Reports do not provide unrestricted literary/music interpretation, lyrics, audio analysis or comprehensive release histories. No project license has been selected. Existing recovery evidence is historical; this audit did not restore the owner's database.

Before deployment, follow [PUBLIC_RELEASE_PREPARATION.md](PUBLIC_RELEASE_PREPARATION.md), [DEPLOYMENT.md](DEPLOYMENT.md), [HUMAN_REVIEW.md](HUMAN_REVIEW.md) and [OPERATIONS.md](OPERATIONS.md):

1. Obtain explicit owner authorization for public application deployment and actual hosting/database plans; verify current account quotas, regions, provider terms and a $0 ceiling without paid fallback.
2. Complete real human semantic review and record reviewer/scope/results honestly; make any correction through approved versioning/withdrawal paths.
3. Create a separate deployment PostgreSQL database only after authorization; use private credentials and verified TLS. Preserve development data and validate private backup/restore procedures.
4. Use the reviewed CI-green commit/image, production profile, exact HTTPS origin and private database confirmation. Keep AI/provider flags disabled initially; seed only reviewed demo resources, never development history.
5. Approve accurate public privacy copy after checking hosting log fields/retention. Externally verify HTTPS, headers, routes, keyboard/mobile/source behavior, DB TLS, zero AI reservations and restart persistence before claiming a public demo.

No deployment, payment, visibility, licensing or GitHub metadata/release mutation is implied by these instructions.

## Hiring presentation and owner priorities

The recruiter path now exposes the problem, genuine screenshots, release status, stack, concrete engineering work and CI quickly. A senior reviewer can trace invariants into code, SQL and real PostgreSQL tests. The absence of a verified public demo is disclosed rather than filled with an invented link. The application is more involved than many junior portfolios; the owner should demonstrate a small end-to-end change and explain the transactions independently.

Five prioritized owner actions:

1. Complete the five independent exercises and practise the guide without AI assistance; explain one failing regression from source through SQL.
2. Conduct and record real human semantic and keyboard/accessibility review, distinguishing owner review from an external reviewer.
3. Maintain the dependency/advisory checks and rerun the complete pipeline for future patches; keep dated evidence current.
4. Decide separately whether to grant a project license and authorize public hosting; neither is necessary to describe current local evidence honestly.
5. If a demo is approved, execute the exact isolated deployment/privacy/recovery checklist and add its URL only after external verification.

Recommended CV wording: “Developed an agent-assisted Java 21/Spring Boot and PostgreSQL Books/Music application with exact provider identities, field-level provenance, durable research jobs and fenced report publication. Verified database concurrency and rollback with real PostgreSQL integration tests, plus React browser/accessibility and container TLS/persistence checks.” Use only claims you can explain and demonstrate; do not claim commercial users, solely handwritten development or production readiness.

## Separate skeptical review and publication gate

A separate skeptical pass reviewed the complete patch and both new documents against source/test references, covering identity, rollback/concurrency, provenance, provider failures, security, accessibility and documentation. It corrected an exercise that had assumed a controllable clock; it now follows the actual integration test’s disposable-database lease expiry. No unresolved Critical, High or material Medium issue was identified within this review scope. For this patch, application/schema invariants remain unchanged; executable-input changes are the compatible development-tool patch and pinned runtime OS-library security fix. Do not commit/push if a material issue or required check remains unresolved. The final handoff records actual commit/remote equality and hosted CI status after publication.
