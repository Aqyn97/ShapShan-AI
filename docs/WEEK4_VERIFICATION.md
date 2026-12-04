# Week 4 release verification

Verification dates: December 3–4, 2026, Asia/Almaty; individual source/usage timestamps are UTC. Candidate version **1.0.0-rc.1**. The private approved baseline was `2887673945cc2c5c28c84c38af868334e80ae0f6`, hosted success [46907558058](https://github.com/Aqyn97/ShapShan-AI/actions/runs/46907558058).

Status: **Week 4 implementation complete; external release prerequisites pending.** Post-review verification passed locally; private-main publication and hosted CI are verified separately below. No public deployment or independent human review is claimed. Final publication evidence is recorded separately below after observation, without inventing a self-referential commit SHA.

## Product and source scope

Guest Books/Music discovery and exact identity are preserved. Reports now show quick understanding, essential facts, documented context, ideas, labeled subjective suggestions, detailed evidence and missing information. New private category feedback cannot alter/withdraw reports. The original contextual library contains **35 units, 10 Book works and 2 recordings**. Exact Wikidata P648/statement references were checked against the December 3 retrieved snapshots; source revision, review time, identity and unit support persist in immutable values. Music templates retain exact recording/production/composition scope. No plot reconstruction, lyrics, cover, copyrighted description, mood/audio analysis or unrestricted AI prose was added.

Ten Music entries were targeted. Two normalized source samples succeeded December 3; the next MusicBrainz query returned HTTP 503 and that collection campaign stopped. Eight missing entries were not fabricated. December 4 successful live API observations do not retroactively prove uptime during that collection. The small library is separate from normal live discovery.

## Baseline, migrations and recovery

Before significant changes the unchanged complete Week 3 suite passed: 174 backend, 44 PostgreSQL, 21 frontend and 36 browser tests. An earlier baseline attempt stalled in mapped-port PostgreSQL authentication despite a healthy container; only the disposable owned resources were stopped and the unchanged retry passed. This environment failure was not reclassified as an application pass.

A private pre-V4 custom-format backup (101,572 bytes, owner-only archive/directory) was actually restored to a disposable PostgreSQL on December 3. All **24 public tables** matched counts and sorted-row digests, including 10 reports, 204 claims, historical Book/Music AI reports and three reservations.

V4 applied normally to the preserved V3 development database on December 4. **All 23 existing data tables matched their original counts and digests**, excluding only the intentionally extended Flyway ledger. V1–V3 were unchanged. V4 adds persistent provider controls, immutable permission/review policy metadata, private bounded feedback and reviewed demo references; prior facts/reports/quotas are not rewritten. New normal submissions subsequently created four reports (two facts-only, two AI-organized): final totals **six canonical items, 14 reports, five reservations**. Each selected Book work and recording still has exactly one canonical row. The two approved historical AI reports remain unchanged and readable. The recovery archive and named development volume are preserved, never committed.

A second private backup of the final populated V4 database was restored on December 4: **all 28 tables matched counts and row digests**, preserving six canonical items, 14 reports and five reservations. The new archive is 116,913 bytes, ignored and owner-only; the original pre-V4 archive is retained separately. Both restore containers were disposable and only ShapShan’s database was started/stopped for the final drill.

## Controlled live acceptance — December 4

| Check through normal Java backend | Actual observation |
| --- | --- |
| Open Library existing smoke script | TITLE 200 (10 matches), AUTHOR 200 (280), ISBN 200 (1); bounded returned sizes 2/2/1 |
| MusicBrainz title | 200, 195 matches, two returned |
| MusicBrainz title + M83 | 200, 43 matches, two returned |
| MusicBrainz artist-only M83 | 200, 470 matches, two returned |
| Exact Book selection | OL45804W / Fantastic Mr Fox; repeated 200 reused original canonical UUID |
| Exact recording selection | e83bc6ba-eff9-412c-8c11-5153672f25e7 / Midnight City; repeated 200 reused original canonical UUID |
| Persisted recording scope | One composition, five sampled releases, 17 scoped credits; recording/work scopes remain distinct |
| New facts-only Book | Report 67ec1597-a22a-4dc6-83ef-41033393d053, version 5, 20 original claims including contextual units |
| New facts-only Music | Report b358e917-4192-4e9b-a281-a0546e63e17d, version 3, 50 original claims including contextual units |
| Sources and reload | Exact HTTPS provider URLs, original values/retrieval dates, quick units, immutable reload and HTTP 200 compatible facts reuse |

Live normalized shapes were compatible with the existing deterministic provider contracts: ordered artist credits, optional/null values, linked work scopes and sampled release limitations remain explicit. Fixtures cover malformed/oversized/timeout/429/502/503 and missing-data cases; successful live responses do not establish all-provider coverage. No provider was load-tested. Persistent coordination and safe codes now distinguish transport causes, HTTP errors, local capacity and backoff; historical failures without diagnostic evidence are not assigned invented root causes. No stale-after-expiry fallback is implemented; saved reports remain usable without a provider.

## Actual optional inference

Owner Free-plan confirmation and private flags were retained; authenticated approved-model availability passed before the new campaign. No billing, key reset or alternate provider was used. Only **two** of the maximum four additional calls were needed, through normal Java admission and the existing shared ledger.

| Category | Actual report | Model | Selected IDs | Input | Output | Total |
| --- | --- | --- | ---: | ---: | ---: | ---: |
| Book | 46260876-04d9-48d5-adfb-f64c0d4bf699 (v6, AI_ORGANIZED) | openai/gpt-oss-20b | 3 | 762 | 427 | 1189 |
| Music | 59c610f8-8d1d-4867-b21b-5946e2c7ec67 (v4, AI_ORGANIZED) | openai/gpt-oss-20b | 2 | 633 | 177 | 810 |

Both reservations succeeded. New usage **1,395 input + 604 output = 1,999 tokens**. Lifetime history: **five requests, 4,420 input + 1,709 output = 6,129 tokens**, including the original valid abstention. No raw prompt/model response is retained. Compatible enrichment returned the same report with HTTP 200; view/reload/reuse added no reservation. The final ledger had no pending RESERVED entries. Original Book/Music reports and all three prior reservations remain intact. These are actual provider-reported tokens, distinct from synthetic fixture usage.

## Automated and browser verification

The complete required suite passed after context provenance and feedback-label fixes: **194 backend unit/provider/evaluation, 52 PostgreSQL integration, 24 frontend and 45 browser tests = 315 tests** across those four categories. The original 80 synthetic AI contract cases are included in backend counts; they are not counted again. Type checking, ESLint, formatting, production frontend build, wrapper, policy and whitespace checks passed. The post-review complete rerun exited successfully with those same counts; separate fixture performance and rebuilt-container outcomes follow below.

The first new feedback browser journey exposed an implicit-label issue across three viewports; it was corrected with explicit label binding and all 45 journeys then passed. Live browser harness work also revealed local guest-limit and harness context/timing constraints; verification retained the normal limit, paced navigation and never substituted provider responses. These harness attempts did not issue inference.

## Production package

Digest-pinned multistage image: Java 21 non-root UID/GID 10001, compiled React and API, read-only/capability-dropped/process-bounded local runtime. Production configuration rejected insecure database TLS before Hikari connection. A **separate** actual PostgreSQL using hostname/certificate-verified JDBC TLS and local trusted HTTPS served two reviewed previously retrieved demo snapshots. No development dump, client/AI quota history or environment secret was copied.

Six report scenarios (Books/Music × desktop/tablet/mobile) passed axe with zero violations, no overflow/artwork, direct routes, source inspection and reload. API errors remained JSON, hashed assets immutable, disabled discovery explicit and report view/reload caused zero submissions. Restart preserved complete report values and UUIDs; demo preparation/view left zero AI reservations. Final December 4 rebuilt-image samples were **263.2MiB after seed / 267.2MiB after browser at a 512 MiB limit**, 33/33 process/thread entries. These are snapshots, not peak memory or a hosted capacity guarantee. The final local image manifest list is `sha256:d8063e7d800d1ae5f35da6ed4d659a658566f739ca3d4219ade2f2091b9c0ff8`; this is local build evidence, not a published registry image.

## Security, accessibility and review

[Separate skeptical implementing-agent review](RELEASE_REVIEW.md) covered identity/scopes, migration safety, rollback/concurrency, leases/fences, immutable provenance, quota/UNKNOWN behavior, provider policy/failures, guest abuse, feedback privacy, XSS/SSRF/SQL, configuration/headers/TLS, container/recovery, accessibility and documentation. All identified critical/high/material medium implementation findings were resolved; no independent human approval or penetration test is claimed.

`npm audit`: zero known advisories in the observed locked set. OSV batch query: no entries for **103 Java runtime coordinates**. Docker Scout required sign-in. A temporary **Trivy 0.77.0** binary, verified against its official release checksum, scanned the local arm64 runtime OS instead. Initial Alpine 3.24.4 findings were three unique HIGH advisories / nine package findings (BusyBox CVE-2026-140044; OpenSSL CVE-2026-107494/CVE-2026-124709), plus four MEDIUM advisories (Expat CVE-2026-124317/CVE-2026-128241/CVE-2026-134703; zlib CVE-2026-4738). Exact official fixes were verified in both aarch64/x86_64 indexes and pinned in Dockerfile. The final **all-severity scan of 73 runtime OS packages found zero known advisories**, and the rebuilt production checks passed again. Builder/database images and other binary ecosystems were outside that OS scan; Java Maven coordinates were checked separately. Scans do not prove zero vulnerabilities. Private-value scans compare configured contact/key/password in memory against repository and local audit text without printing values. `.env` stays ignored/0600; no secret, backup, database, log, build output, private contact or unrelated project is included in the reviewed diff.

Automated axe, keyboard source/control navigation, responsive/reflow, focus and reduced-motion journeys are scoped evidence, not complete WCAG 2.2 AA certification. Genuine local production and normal live-source screenshots are under `docs/screenshots/week4-*`; desktop/mobile layouts were visually inspected. Only original CSS/SVG artwork is used.

## Human review, hosting and limits

[Human rubric and manifest](HUMAN_REVIEW.md): 20 honest cases = 12 contextual previews + eight actual snapshot versions from two reviewed public identities. **Zero independent human reviews**. Twenty representative published reports remain a target; previews/versions do not manufacture target completion or a 95% accuracy claim. Contextual usefulness and coverage require human assessment.

[Deployment candidate](DEPLOYMENT.md): Render Free + separate Neon Free, subject to current account/terms/region/quota/provider approval. Actual local implementation spend **$0**; no public hosting account/service, card attachment, paid upgrade, license/visibility change or stable tag was created. Free tiers sleep, cold-start and suspend/deny writes at limits; local memory is not measured Render 0.1-CPU capacity. Public deployment requires explicit owner authorization, provider registration/non-commercial compatibility, separate durable database, secure secrets, private off-host recovery, real HTTPS/proxy/egress verification and an external browser journey. **No public URL exists.**

Remaining limits: small context/library/model sample, community-source errors, unavailable plot/mood/listening analysis, incomplete sampled releases/credits, no stale expired-cache serving, manual feedback retention, direct proxy IP shared guest quotas, no full multi-instance capacity or public infrastructure certification, point-in-time scanner/ecosystem scope, independent human sample pending. See OPERATIONS.md for correction/withdrawal and retention; PORTFOLIO.md for supportable CV wording.

## Measured fixture performance — December 4

Apple M2, eight CPUs, 8 GiB RAM, macOS 26.6.2 arm64; Docker VM approximately 4 GiB. Java heap 384 MiB, PostgreSQL container 384 MiB, Hikari five connections. Only disposable fixture providers: 10 ms pacing, local HTTP, no intentional added latency. Reports were newly persisted before warm reads; search keys were unique/cold. Two concurrent clients per workload; 170 sampled ordinary operations, zero request errors. One expected provider-error sample is separate.

| Operation | Samples | Median ms | p95 ms |
| --- | ---: | ---: | ---: |
| Saved report, warm | 50 | 3.241 | 9.103 |
| Canonical details, warm | 50 | 4.066 | 11.489 |
| Duplicate research reuse | 50 | 15.526 | 29.298 |
| Uncached fixture search | 20 | 13.415 | 44.910 |

Simultaneous new Book/Music submissions: admission 30.211/51.464 ms; submission-through-publication 613.945/613.983 ms. First observed non-QUEUED states were 504.475/505.127 ms after submission: polling-based **upper bounds on acquisition**, not isolated database acquisition times. Two new admissions do not establish a new-job p95 distribution. Java RSS snapshot 270,992 KiB (264.6 MiB), not peak usage. Music fixture failure returned 503/HTTP_503 in 17.699 ms while independent Book discovery remained available.

Observed saved-report, duplicate-submission and fixture-search p95 were below proposed 300/500/3000 ms targets respectively; this is a small local fixture result, not live-provider latency or production capacity. No correctness/rate/quota protection was relaxed to meet targets. No speculative N+1 rewrite was needed; bounded catalog/report queries and wire-budgeted caches remain. Production memory measurements use the separate 512 MiB image check above.

## Final post-review verification and publication

`./scripts/verify.sh` passed after the skeptical review: backend/PostgreSQL, locked frontend checks/build, 45 actual full-stack fixture journeys, wrapper, repository policy and whitespace. `docker build` and `scripts/production-check.py` then passed on the final image with separate HTTPS/TLS PostgreSQL and restart/source/accessibility checks. The opt-in performance harness measured the results above, reran all 45 browser journeys successfully and exited 0. Live browser acceptance separately passed six Book/Music viewport scans, historical/new AI reports, source access, keyboard navigation and immutable reload with zero POSTs.

Implementation commit **f2a1c9b5372f82aaaf66badd736de2a00dfcf079** was pushed normally to private main. Hosted [workflow 47304747773](https://github.com/Aqyn97/ShapShan-AI/actions/runs/47304747773) completed **successfully**, including backend/PostgreSQL, frontend, full-stack browser and production image/HTTPS/TLS checks. The additional OS scan then identified the base-image advisories above; this follow-up pins their fixes, records final V4 recovery and refreshes genuine production screenshots. Its local all-severity OS scan and complete production harness passed. The follow-up’s actual remote SHA and hosted result are checked after push and returned in the final report, avoiding a self-referential commit hash. No public deployment, human approval or stable release is announced.

Only the owned development Java/Vite supervisor and Compose database service were stopped. Disposable verification resources were cleaned by their harnesses. The development volume, private recovery archive, 14 reports and five reservations remain preserved. Final private-value, wrapper, artifact/whitespace and remote-identity checks passed before publication; no project license, visibility or public service change was made.

## Hosted fixture follow-up

The security-patched checkpoint `284892a9b1d88353851a341dedb145ea7ca01a71` reached hosted [run 47306641703](https://github.com/Aqyn97/ShapShan-AI/actions/runs/47306641703), which failed in the pre-existing redirect fixture: expected 409, observed 502/RESPONSE_TIMEOUT under its shared 250 ms allowance. PostgreSQL/frontend/container stages were correctly not counted as passes in that run. The normal response fixture now permits 2s to avoid coupling redirect semantics to cold-runner timing; the separate timeout case explicitly retains the original 250 ms bound, uses a valid delayed empty-search payload, and asserts RESPONSE_TIMEOUT plus exactly one request. No production timeout, redirect rule, retry count, required assertion or failure gate was relaxed. The complete local suite (194 backend, 52 PostgreSQL, 24 frontend, 45 browser) and exact rebuilt-image all-severity OS/production checks passed again after this fix; its actual final hosted result is inspected after push.
