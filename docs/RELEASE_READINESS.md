# Release readiness

Final portfolio owner steps are in [PUBLIC_RELEASE_PREPARATION.md](PUBLIC_RELEASE_PREPARATION.md); complete-history/privacy and publication-surface findings are in [PUBLIC_REPOSITORY_AUDIT.md](PUBLIC_REPOSITORY_AUDIT.md). No public release, visibility change or independent human review is claimed.

Current Week 4 verification is recorded in [WEEK4_VERIFICATION.md](WEEK4_VERIFICATION.md). The earlier Week 1–3 sections below are preserved historical checkpoints; their pending Week 4 statements do not describe the current implementation.

## Historical Week 1–3 acceptance

Latest acceptance date: **2026-12-02**, Asia/Almaty. **Week 2 complete and fully verified for bounded evidence selection**, including one genuine AI-assisted publication and cache/reload verification. The completed live acceptance and post-live checks are recorded at the end of this document; earlier pending statuses are historical. The new publication's exact SHA and hosted CI outcome are checked after push and returned in the final verification report.

# Week 1 release readiness

Verification date: **2026-11-29**, Asia/Almaty.

## Status

**Week 1 complete and fully verified.** Final deterministic checks and the required live-provider verification succeeded on 2026-11-29. The normal development stack used real Open Library data with an operator contact configured only in ignored `.env`. Title, author, combined title/author and ISBN searches succeeded, and a real browser selection persisted canonical metadata with provenance. Repeated selection reused the same UUID. No production deployment is claimed.

Hosted CI run [46251055306](https://github.com/Aqyn97/ShapShan-AI/actions/runs/46251055306) succeeded for the previously published verification baseline `e658ad6855d1d9340866f0d9c6bfd490d5eb1fcd`. The connected GitHub API independently confirmed job `verify` (141309204999), including all required verification steps; failure-diagnostic upload was correctly skipped. Any new commit's hosted result must be reported separately.

## Execution checklist

- [x] Inspect environment, existing history and remote ownership; preserve initial README commit.
- [x] Implement Java backend, PostgreSQL/Flyway constraints and evidence persistence.
- [x] Implement real Open Library adapter, exact identity, ISBN handling, cache and resilience.
- [x] Implement responsive frontend, source trail and supporting pages.
- [x] Verify disposable PostgreSQL migrations, concurrent selection and rollback.
- [x] Verify frontend and actual full-stack browser journeys with synthetic upstream.
- [x] Capture genuine application screenshots and document fixture context.
- [x] Write architecture, policy, threat model, CI and development workflows.
- [x] Perform separate skeptical engineering/security review and fix material findings.
- [x] Complete final post-review verification and secret/artifact/whitespace checks.
- [x] Run separately identified live Open Library smoke and real full-stack selection with operator contact configured.
- [x] Commit/push verified changes and confirm hosted GitHub Actions run 46251055306 succeeded.

## Environment observed

Existing private `Aqyn97/ShapShan-AI`, main, initial commit `d92b263012c91a11f4c3e1d31daf471027bfcdba`; no initial uncommitted changes. Java Temurin 21.0.11; Maven 3.9.12; Node 24.22.1; npm 11.19.1. Docker client/engine 29.9.2; Docker Desktop initially stopped and started for verification. GitHub CLI was absent; Git and the connected GitHub integration are used. Initial free disk space approximately 24 GiB. Selected ports did not conflict with existing services. No unrelated repository was modified.

## Verification evidence

| Check | Actual command / harness | Latest observed result |
| --- | --- | --- |
| Backend unit/security/ISBN/input | `cd backend && ./mvnw -B -ntp verify` | 20 non-provider tests passed |
| Provider deterministic HTTP fixtures | same Maven command, OpenLibraryTest | 20 provider-related tests passed, including the contact-configuration regression |
| PostgreSQL integration | same command, CatalogIT with PostgreSQL 17.12 Testcontainers | 11 passed; clean migration, FK/uniqueness/checksum, canonical concurrency, reversed author order, rollback and API contracts |
| Frontend | `npm run typecheck && npm run lint && npm test && npm run build` | passed; 9 Vitest tests |
| Browser | `CAPTURE_SCREENSHOTS=1 python3 scripts/e2e.py` | 18 passed across Chromium desktop 1280×720, mobile 390×664 and tablet 768×1024 profiles; home/details axe scans, no horizontal overflow and keyboard journey |
| Dependency audit | `npm audit --omit=dev --audit-level=moderate` | no reported production vulnerabilities at verification time; not a guarantee against undisclosed issues |
| Wrapper / artifact policy / whitespace | `python3 scripts/check-wrapper.py`, `python3 scripts/check-repository.py`, `git diff --check` | passed on the final reviewed implementation; repository files checked |
| Normal local startup/shutdown | `scripts/dev.sh` with real Compose PostgreSQL, then targeted Ctrl+C/stop | Java health and frontend HTTP 200; owned processes/service stopped, data preserved |
| Live Open Library | `python3 scripts/live-smoke.py` | passed: TITLE 10 matches, AUTHOR 273, ISBN 1; each HTTP 200 |
| Live full-stack browser | `cd frontend && npm run verify:live` | passed: real selection/provenance, repeated UUID, desktop/mobile axe scans with zero violations |
| Hosted Actions | GitHub API: run 46251055306, job 141309204999 | success: wrapper/repository policy, backend/PostgreSQL, frontend and full-stack browser steps |

Browser suite: five cases per viewport use the actual Java backend, PostgreSQL and a synthetic upstream; one case per viewport mocks the API failure response. These are not live Open Library tests. Playwright device profiles emulate Chromium viewports, not real-device or Safari verification. Screenshots with `-live` in their names use real provider metadata; `book-fixture.png` explicitly retains synthetic data. All are genuine browser renders.

## Separate review pass

This is a distinct skeptical review pass by the implementing agent; it is not represented as an external human or separate-agent sign-off.

| Severity | Finding | Fix / regression |
| --- | --- | --- |
| High | Initial Boot 3.5 selection had ended OSS support | Moved to supported maintenance Boot 4.1.3, compatible Springdoc/Jackson and Boot-managed Testcontainers 2; reran backend tests |
| High | Shared contributor writes across works could lock in opposite order | Sorted author insert order, preserved credit order; real PostgreSQL concurrent reverse-order regression |
| Medium | ISBN constraint initially checked shape only | Added database checksum constraint and rejected-invalid-ISBN integration regression |
| Medium | Live requests could run with missing operator contact | Fail closed until contact is configured; no invented/noreply contact, explicit local warning and regression |
| Medium | Initial nested complementary landmark and initial-route focus interfered with accessibility | Appropriate section, focus only on route transitions, focusable skip target; all viewport axe and keyboard cases pass |
| Medium | Unsupported HTTP method could enter generic error handling | Explicit 405 mapping plus redaction/method integration regression |
| Medium | Retry-After initially shortened pauses beyond one day | Preserve valid provider durations with overflow-safe timestamp arithmetic; numeric/date header regression |
| Low | Browser ISBN assertion matched both facts and collapsed evidence | Scoped assertion to the edition article; preserved expected behavior |
| Low | ESLint initial version pairing had an incompatible peer range | Supported ESLint 10 + Hooks 7.1.1, exact lock, no force/legacy bypass |
| Low | Development shutdown could leave child processes running | Owned process groups with targeted termination; no broad process/container cleanup |

Also reviewed: exact work and edition IDs, ISBN normalization, immutable snapshot/provenance consistency, no network calls inside transactions, provider allowlist and redirect paths, timeout including delayed body, cache load coalescing, 429/Retry-After and 5xx distinction, bounded threads/pool/body/caches, no forwarded-IP trust, guest mutation intent, no raw HTML, query/credential redaction, minimal Actuator, frontend source links and missing facts, original artwork and licensing status. No unresolved critical/high/material-medium implementation finding remains in the reviewed local scope. This is not a penetration test or dependency vulnerability certification.

## Remaining boundaries

The controlled live smoke is successful, but it is a small point-in-time sample and does not establish provider uptime, exhaustive catalogue correctness or load readiness. A future public release needs policy registration review, project licensing/visibility decisions, HTTPS same-origin hosting, network egress enforcement, frontend static security headers, distributed abuse design and retention/refresh operations. These are not claimed as deployed controls. No production deployment, music integration, paid inference, AI jobs or report tables exist.

## Publication evidence

- Repository: https://github.com/Aqyn97/ShapShan-AI (private).
- Implementation commit: `19f69e11cb80b2cccf262e28edcc337b61168642`, main; initial history preserved.
- Push succeeded. `git ls-remote origin refs/heads/main` returned the same implementation SHA and `git rev-list --left-right --count HEAD...origin/main` returned `0 0` immediately after that push.
- This subsequent documentation update records those observations; consult current Git history for its own commit SHA. No force push, branch deletion, visibility change or public deployment was performed.

## Final live verification — 2026-11-29

Normal stack: `scripts/dev.sh`, live provider origin, PostgreSQL development volume, guest access. No fixture server or API mocks were used for this section. Operator contact was entered privately into ignored `.env`, never copied into code, logs, documentation or screenshots.

| Query | Mode | HTTP / observed matches |
| --- | --- | --- |
| The Left Hand of Darkness | TITLE | 200 / 10; 2 returned |
| Ursula K. Le Guin | AUTHOR | 200 / 273; 2 returned |
| The Left Hand of Darkness + Ursula K. Le Guin | combined TITLE/author | 200 / 5; 2 returned |
| 9780140328721 | ISBN | 200 / 1; 1 returned |

Live selection: work `OL45804W`, edition `OL7353617M`, author `OL34184A` (Roald Dahl), publisher Puffin, edition date October 1, 1988, normalized ISBN-13 `9780140328721`. The exact provider title is “Fantastic Mr Fox” at work level and “Fantastic Mr. Fox” at edition level. Work first-publication date was missing and remained explicitly unavailable.

The actual browser search → select → details journey returned canonical UUID `05c15b79-aa37-48be-ab36-ba049f9dfd0b`. Repeated UI selection and API resolution reused it. Direct SQL after repetition confirmed **1 work, 1 edition, 3 sources and 13 evidence records** for this selected work. Source URLs, retrieval timestamps and SOURCE_SUPPORTED_METADATA evidence were present. The live browser made only same-origin requests; no book cover images or other third-party artwork were fetched by the page.

Desktop 1280×800 and mobile 390×844: no horizontal overflow, zero axe violations. Captured `search-live.png`, `book-live.png` and `book-live-mobile.png`; visually inspected, with original CSS artwork and no operator contact displayed.

Narrow upstream JSON field/type inspection matched deterministic fixture assumptions. Supported variations observed: missing work date, ISBN candidate author names unavailable before resolution, and different work/edition title punctuation. No material application defect was discovered. The opt-in release harness was corrected to assert the actual work title and use an explicit browser context for axe; normal CI remains deterministic and never executes live verification.

## Final rerun and focused review

After live verification, `./scripts/verify.sh` passed again: **40 backend unit/provider tests, 11 real PostgreSQL integration tests, 9 frontend tests and 18 deterministic browser tests**. Wrapper verification, locked npm installation, TypeScript, ESLint, production build, artifact/secret patterns and whitespace checks passed. `npm run format:check` passed for the new opt-in live harness. No tests were suppressed or weakened. The live harness is never part of normal CI.

Focused independent review of this follow-up: no unresolved critical, high or material medium findings. No application runtime code or schema changes were necessary. Existing deterministic coverage already exercises missing work metadata and different work/edition titles; the new opt-in harness adds real-source identity/provenance and repeated-selection checks. Two low-severity harness assumptions were corrected (work title punctuation and axe's explicit-context requirement), with a successful full live rerun.

Privacy verification compared the configured contact in memory against all tracked/non-ignored files and local logs/results without displaying it: no occurrences outside ignored `.env`. Local file permissions are 0600, and `.env` is not tracked. Screenshots were visually reviewed and contain no contact or third-party cover art. No unrelated files, repository visibility, deployment, AI or Music functionality changed.

Only ShapShan AI's owned Java/Vite processes and dedicated Compose service were stopped. The development database volume and its verified real canonical record are preserved. Disposable test containers were cleaned up by their own harnesses. The final follow-up commit and its hosted workflow are verified after push and reported separately from the successful baseline run above.

## Publication checks resumed — 2026-12-01

The checkout and remote main still matched `e658ad6855d1d9340866f0d9c6bfd490d5eb1fcd`; only this reviewed release evidence and opt-in harness were pending. The November 29 live and deterministic verification results above were preserved, not relabeled as new runs. Rechecked the complete change set, wrapper integrity, repository artifact policy, whitespace and contact privacy before publication. The contact remained solely in ignored local configuration with 0600 permissions and was absent from tracked/non-ignored files and local logs/results. Both application ports were closed; Docker Desktop was stopped. No development volume deletion was performed. Repository ownership and private visibility were confirmed again. The newly pushed commit's hosted workflow is checked separately from the baseline run.

# Week 2 implementation verification — 2026-12-01

Status at the initial December 1 checkpoint: **Week 2 implemented with external verification pending.** Deterministic checks and live non-AI provider verification had passed; no live AI success was claimed at that point. The implementation checkpoint and successful hosted verification are recorded below. Week 1 baseline `ee8f95de4a65128d6cb4fcd76953868e4f6ea0c5` passed unchanged verification before implementation: 40 backend unit/provider tests, 11 PostgreSQL integration tests, 9 frontend tests and 18 browser cases.

Checklist:
- [x] Inspect baseline, conventions, source policies and official provider documentation.
- [x] Add forward-only V2 migration, durable admission/acquisition, leases/fencing and immutable reports/claims.
- [x] Add facts-only pipeline, eligible contextual evidence, optional exact-ID Wikidata and original curated identity explanations.
- [x] Add disabled-by-default Groq structured ID selection, local validator and persistent quotas.
- [x] Add research UI, controlled polling and shareable source-linked reports.
- [x] Add 40 distinct synthetic evaluation cases and new unit/integration/browser regressions.
- [x] Migration-on-existing-data check and genuine live screenshots; final suite results recorded below.
- [x] Complete focused engineering review and privacy/diff checks.
- [x] Publish the verified checkpoint and inspect successful hosted CI.
- [ ] Live Groq: owner free-only confirmation and privately configured key; no live attempt has been made.

Observed deterministic workload: 100 equivalent concurrent submissions through a 20-thread local pool returned one job; 8 competing acquisition callers returned one lease; 100 quota reservation callers yielded one reservation. These are controlled local tests on the existing ARM64 MacBook and PostgreSQL 17.12, not a production capacity benchmark. Initial migration failure (the existing multi-column source constraint is named sources_check) was corrected in V2 after inspecting the untouched Week 1 schema. No applied Week 1 migration was edited or database reset.

Review corrections: final transaction-time lease/fence recheck prevents publication if a lease expires mid-transaction; a delayed-publication PostgreSQL regression verifies rollback. Withdrawal changes future request identity. Existing cached reports and active jobs are reused before admission limits. Structured classifications render actual JSON values rather than object placeholders. API/model endpoints remain fixed or validated; no prompts, API keys or operator contact are exposed.

## Live normal-stack observations — 2026-12-01

V2 upgraded the preserved Week 1 development database without resetting data. Work OL45804W, edition OL7353617M and canonical UUID 05c15b79-aa37-48be-ab36-ba049f9dfd0b were retained. The controlled live smoke returned title HTTP 200 (10 matches), author HTTP 200 (274 matches) and ISBN HTTP 200 (one match). Real UI selection and repeated selection retained the canonical ID and five source records.

Exact-ID Wikidata enrichment matched Q2320903 and retained P31/P136/P577 structured statements with qualifiers and references. The final facts-only report 242c062b-1e82-442b-ac47-aecaf9962e1b (version 2 after stable fingerprint normalization) contains 17 facts: 13 existing bibliographic values, one original curated identity explanation and three Wikidata classification fields. Reload and explicit repeat reused the published report. Open Library facts remain excluded from inference. No live Groq request was made.

Captured and visually inspected research-live-desktop.png (1280×800), research-live-tablet.png (768×1024) and research-live-mobile.png (390×844): no horizontal overflow, zero axe violations, original CSS artwork and no remote cover images. Existing live discovery/detail screenshots were recaptured on this date. Browser requests remained same-origin. Original metadata retrieval timestamps are retained.

Separate skeptical engineering review by the implementing agent (not independent human approval): corrected material medium issues in end-of-transaction lease expiry, frozen report headers and polling after network errors; PostgreSQL/frontend regressions cover the corrections. Deprecated Wikidata identity statements are now rejected, and Retry-After HTTP dates use the shared parser. Reviewed cross-content keys, immutability, admission/queue limits, UNKNOWN reservation retention, outbound endpoints, source eligibility and redaction. Additional regressions verify persistent daily quota boundaries, recovery through new service instances, withdrawal, no-context fallback and safe public job DTOs.

Further review corrected a material medium deduplication edge case when context collection updates the job snapshot: active collection is now reused before deriving a new request key, with a regression that adds edition evidence during collection. Fingerprints use canonical JSON and UTC timestamps; a timezone-change regression verifies stable identity. Strict AI parsing rejects trailing documents/prose. Research actions are keyed by book identity, and manually curated dates are labeled reviewed. No unresolved material finding is known; final verification remains the publication gate.

## Final verification and operational state — 2026-12-01

`./scripts/verify.sh` passed on the reviewed runtime: wrapper integrity; backend unit/provider and real PostgreSQL tests; locked npm install; TypeScript; ESLint; Vitest; production build; all 24 browser cases; repository policy; whitespace. After refining evaluation scenarios and adding key-redaction/unsafe-model-output regressions, backend `./mvnw -B -ntp verify` passed again: **96 unit/provider tests and 31 PostgreSQL integration tests**, zero failures/errors/skips. Frontend: **13 tests passed**. Browser: **24 passed** across desktop, tablet and mobile. `npm run format:check` passed. The intentional server-error fixture emits a safe RuntimeException category while verifying generic public errors; this is not a suite failure.

All 40 synthetic contract cases passed with explicit agent-reviewed scenarios, scoped allowed IDs and expected outcomes. Eight accepted selections/abstentions and 32 malformed/unsafe outputs are contract checks, not a measured human accuracy score. Additional parser and relational tests cover trailing output, unknown IDs, cross-content claims, no-context fallback, immutable versions, rollback, daily quota persistence and restart recovery. One hundred equivalent submissions returned one job; eight acquisition contenders returned one lease; one hundred quota contenders returned one reservation. Local concurrency is not a production benchmark.

No unresolved critical, high or material medium finding remained after the separate review and regressions. Residual limits: no human semantic evaluation or live Groq quality/usage result; optional AI orders evidence rather than writing literary prose; sparse catalog facts remain sparse; Wikidata request pacing/backoff is process-local and cached statements have no automatic refresh; guest quotas are not complete bot protection; operations require manual review of failed work and withdrawal; no production deployment or penetration-test claim.

Private-value comparisons against all tracked/non-ignored files and local logs/results found no operator contact or key leaks. The contact remains exclusively in ignored .env with 0600 permissions; Git author/committer identities do not contain that contact. No Groq key is configured and free-only owner confirmation is still absent. The normal development database has **zero AI reservations**, two immutable report versions and one canonical record for OL45804W. No live inference, billing change or paid fallback was used. Generic repository scanning now also checks Groq key patterns.

Owned Java/Vite processes were stopped, then only Compose project shapshan-ai's database service was stopped; its development volume is preserved. Disposable test containers were cleaned by their harnesses. No unrelated project, Music integration, repository visibility or public deployment changed. Week 3 can build on the verified deterministic foundation after owner review; full Week 2 live acceptance still requires confirmed free-only credentials, a bounded real inference with actual usage/output review and cache verification.

## Hosted checkpoint verification — 2026-12-01

Implementation commit **5ec610425146b55eb66eb589c2aaadd7e39131ac** was pushed to the existing private Aqyn97/ShapShan-AI main branch. Git ls-remote matched the local SHA, with zero commits ahead/behind and a clean working tree. GitHub API confirmed [Application verification run 46698085318](https://github.com/Aqyn97/ShapShan-AI/actions/runs/46698085318) completed with **success** for that exact commit: repository/wrapper policy, backend/provider/PostgreSQL checks, frontend checks and actual full-stack browser verification all passed. Normal CI used deterministic providers and no live credentials.

This documentation follow-up records the observed checkpoint outcome. Its own remote SHA and newly triggered hosted run are checked after push and supplied in the final verification report; the successful run above applies specifically to the implementation commit. At that checkpoint, full Week 2 live-model acceptance still required the owner's free-only Groq confirmation and private key.

# Final Week 2 live acceptance follow-up — 2026-12-01

Preflight status on December 1 remained **implemented with external verification pending** until a genuine nonempty validated selection could be published. The owner explicitly confirmed the Free plan and privately configured the key. Authenticated model availability passed. The approved runtime configuration is kept solely in ignored owner-only local .env; defaults in Git remain disabled.

Prepared exact real-book identities OL45804W/Q2320903, OL59800W/Q2008211 and OL1168083W/Q208460 with four, four and five eligible contextual/classification fields respectively. The preserved database now also contains their facts-only reports. No reports, reservations or volumes were deleted. OL66554W lacked exact Wikidata enrichment and was not assigned a substitute identity.

Corrected a material medium preflight defect: duplicated attribution caused otherwise eligible real evidence to exceed the unchanged 3500-byte request bound. Compact typed inputs preserve IDs, full values, categories, qualifiers and references; attribution and permissions stay authoritative in the snapshot. Added request-preservation/oversize regressions and safe numeric usage/status audit metadata. No inference validation was weakened.

First actual inference job 4d585011-6084-4ab8-80f2-2d57b8d1d60b completed with accepted empty selection and FACTS_ONLY report 2a55ac3d-a5f9-4b2a-8f3f-8463581598d2. Actual provider usage: 1019 input + 237 output = 1256 total. Reservation outcome SUCCEEDED reflects usage reconciliation, not AI-assisted acceptance. Prompt version 3 clarifies attributed fact-sheet selection; a separate job must wait for normal admission. The original reservation is retained and never reused for another call.

Full deterministic follow-up verification passed after fixing catalog-test isolation: **101 backend unit/provider tests, 31 PostgreSQL integration tests, 13 frontend tests and 24 browser cases**, with TypeScript, ESLint, production build, wrapper/repository policy and whitespace checks. The first full rerun exposed scheduled research workers contending with catalog-test TRUNCATE; catalog-only tests now disable the unrelated scheduler, while actual browser journeys retain real scheduled workers. No assertion or PostgreSQL requirement was suppressed. Formatting also passed.

The persistent five-new-jobs/client/hour bound requires waiting until 17:56:27 UTC (22:56:27 Almaty) before a new live job. No clock, admission record, reservation or quota is altered to accelerate verification. The first successful provider response remains an abstention, so live AI-assisted acceptance is still pending.

# Completed final live acceptance — 2026-12-02

Latest status: **Week 2 complete and fully verified for the constrained evidence-selection architecture.** This bounded acceptance supersedes earlier pending statuses. It does not assert human literary accuracy or broad model-quality validation. Week 3 was not started.

Owner explicitly confirmed the Free plan and configured the key privately on December 1. Authenticated model availability passed on both days. After the first valid abstention, prompt 3 clarified attributed fact-sheet organization. The second new job ran on December 2 after the admission window expired naturally; no clocks, records, reservations or limits were reset. An interrupted verification session was resumed with the preserved database.

Actual campaign: **two live Groq requests**, both model openai/gpt-oss-20b. Request 1: 1019 input / 237 output / 1256 total, empty valid selection, FACTS_ONLY version 3. Request 2: 1044 input / 658 output / 1702 total, four eligible IDs, successfully published AI_ORGANIZED version 4. Campaign totals: 2063 input / 895 output / 2958 total, all derived from provider-reported fields. The input/output figures are durable in two SUCCEEDED reservations; provider totals are retained in safe audit metadata. One AI-assisted report was published: 0329dbdf-8506-4e6f-b112-276935d28c42, job 5949a657-b896-4a5a-8129-3a6c42e2bb0a.

Validated selection: original work/edition context, P136 genre, P577 publication and P31 classification. The first four published claim IDs reproduce the accepted selection digest; all 17 report values match their original persisted source evidence. Cross-content mismatch query returned zero, canonical OL45804W count remained one, and facts-only versions 2 and 3 remain readable. No raw Open Library bibliographic data entered inference. The context is useful for an attributed catalog fact sheet, with no plot, theme or audience assertion. This is implementing-agent review, not human literary evaluation.

Actual browser acceptance: desktop 1280×800 and mobile 390×844, zero axe violations, no overflow, keyboard navigation reaches evidence. Page view and reload submitted no research. An explicit repeated enrichment returned HTTP 200 with the same report; reservation count stayed two and job count stayed seven. Captured genuine research-ai-live-desktop.png and research-ai-live-mobile.png, visually inspected, original CSS artwork and no synthetic model output or remote covers.

Separate skeptical review covered fixed endpoints/disabled redirects, key/contact handling, safe status/count/digest/usage logs, structured membership validation, cross-content keys, historical immutability, one-attempt reservations, ambiguous outcomes, cache identity and guest controls. The request-size issue and catalog-test scheduler contention were corrected with relevant regressions; eligibility and required failures were preserved. No unresolved critical, high or material medium finding is known. Final post-live suite, privacy checks and publication evidence follow.

## Post-live release checks — 2026-12-02

The complete suite passed again after live acceptance: **101 backend unit/provider tests, 31 real PostgreSQL integration tests, 13 frontend tests and 24 deterministic browser tests**, zero failures/errors/skips. Wrapper integrity, locked npm installation, TypeScript, ESLint, production build, formatting, repository artifact/secret patterns and whitespace passed. Normal CI remains deterministic and uses no live credentials.

Owned Java/Vite processes and only Compose project shapshan-ai's database service were stopped. The named development volume and all seven completed research jobs, historical reports and two provider reservations are preserved. No Music integration, Week 3 work, deployment, visibility change, billing upgrade or paid fallback occurred. Final privacy/scope checks precede the authorized private-main publication; the actual new remote SHA and hosted workflow outcome are verified afterward and reported separately.

# Week 3 implementation and live acceptance — 2026-12-02

Status: **Week 3 complete and fully verified for the approved recording metadata and constrained evidence-organization scope.** Hosted CI for implementation commit `fc9bbda3170c133ae957dbd027e16f2df34b1aaf` passed: [run 46906315305](https://github.com/Aqyn97/ShapShan-AI/actions/runs/46906315305). Transient upstream failures below remain disclosed; this bounded acceptance is not an uptime guarantee. This supersedes earlier statements that Week 3 had not started. No independent human music-quality approval or production deployment is claimed.

## Execution checklist

- [x] Inspect private main at approved c78b0cb9cf1e8cb1b2cc3985575879bba1c7eb18; clean original tree; baseline 101 unit/provider, 31 PostgreSQL, 13 frontend, 24 browser tests passed.
- [x] Review official MusicBrainz API, entity/relationship and core/supplementary licensing documentation.
- [x] Implement typed canonical root, forward V3 and PostgreSQL identity/category/source constraints; preserve V1/V2.
- [x] Verify fresh, actual V1 and representative populated V2 upgrades using disposable PostgreSQL.
- [x] Back up and migrate preserved development database; compare historical table counts/digests.
- [x] Implement bounded Music discovery/resolution, scoped provenance and shared research/quota/AI policy.
- [x] Deliver Books/Music UI, deterministic Music evaluation and full-stack accessibility journeys.
- [x] Complete controlled live discovery, exact canonical persistence, facts reports, one successful nonempty Music AI selection and cache checks.
- [x] Capture genuine live-source screenshots, review presentation and privacy, perform separate skeptical engineering review.
- [x] Final post-review complete suite passed: 174 unit/provider/evaluation, 44 PostgreSQL, 21 frontend and 36 browser tests; typecheck, ESLint, formatting, build, wrapper, repository policy and whitespace all passed.
- [x] Hosted run 46906315305 completed successfully for implementation SHA fc9bbda3170c133ae957dbd027e16f2df34b1aaf: backend/PostgreSQL/provider/evaluation, frontend, repository policy and full-stack browser/accessibility steps passed.
- [x] Stop owned Java/Vite and only the shapshan-ai database service; confirm named database volume preserved.
- [x] Commit/push reviewed files to private main; implementation local/remote SHA matched fc9bbda3170c133ae957dbd027e16f2df34b1aaf and the working tree was clean. The documentation-only follow-up is verified separately in the final engineering report.

## Preserved development migration

Before normal startup, the preserved database was at V2. A custom-format pg_dump recovery archive (62,228 bytes) was created under ignored `.local/backups`, directory mode 0700/file 0600. `pg_restore --list` validated the archive structure; a full development restore was not performed. Disposable migrations passed before this backup and normal V3 application. Hibernate validated the resulting schema.

All 13 historical table counts and normalized row digests matched immediately after migration. New category columns were excluded from comparisons of existing root/source/edition/author-link rows; existing factual and identity values were compared unchanged. Baseline counts: four content items, one edition, four contributors, four author links, 14 sources, 44 evidence records, ten snapshots, 120 snapshot-evidence rows, seven jobs, seven reports, 95 claims, four current pointers and two AI reservations. The populated V2 integration test separately proves unchanged serialized historical research/evidence/reservation rows.

Existing canonical Book UUIDs remain unchanged. Week 2 report `0329dbdf-8506-4e6f-b112-276935d28c42`, version 4, remains AI_ORGANIZED with 17 original claims and genuine sources; its actual browser route passed. The original two Book reservations were neither deleted nor reset. After Music acceptance: four Books, two distinct same-title Music recordings, ten completed reports/jobs and three total reservations.

## Actual live MusicBrainz observations

The normal Java adapter used the privately configured genuine contact, fixed HTTPS origin, shared one-request/second pacing and bounded collection. Successful three-candidate search pages were observed:

| Query | Provider total | Returned |
| --- | ---: | ---: |
| Title: Midnight City | 195 | 3 |
| Artist only: M83 | 470 | 3 |
| Midnight City + M83 | 43 | 3 |
| Instant Crush + Daft Punk | 8 | 3 |
| Bohemian Rhapsody + Queen | 236 | 3 |

Totals are mutable provider index results, not popularity or independent truth. Search order changed from the earlier manual observation, reinforcing explicit selection. Recording `dd83a741-ffd9-4c9d-a027-9f09b72d1925` persisted as `2f3b37b4-bdb5-4156-b5dc-0e3455e7d1c7`: duration/release data unavailable, linked composition/writing credits retained, 15-claim facts report `19ef5f23-c098-453a-8c10-5fd57fd327c9`. It was not merged with a richer same-title candidate.

Explicit selected recording `e83bc6ba-eff9-412c-8c11-5153672f25e7` persisted as `b385dda7-c2b0-4dfe-88d3-6bef42a0c5be`. Observed artist M83; duration 243,278 ms; no version disambiguation supplied. Linked composition `8ad1f700-b48a-41fe-bda4-35a1e09d6ca3` remains a distinct entity. Recording-level producers: Anthony Gonzalez and Justin Meldal-Johnsen. Composition-level composers/lyricists: Anthony Gonzalez, Justin Meldal-Johnsen and Morgan Kibby. Other observed recording roles include instrument, vocal and mix. Artist credit alone did not supply these roles.

Five sampled releases include Hurry Up, We’re Dreaming (2011-10-17 and 2011-10-14) and Midnight City/Remix EP entries (2011-09-26 and 2011-09-27), with distinct release IDs and Album/Single groups. These samples do not establish an earliest release. Two sampled release-detail calls returned no retained release-level credits for this recording; no album producer was inferred. Fixture tests independently exercise explicit release-level producer scope and year/year-month precision.

Repeated selection returned the same canonical UUID. Facts report `29f5d7da-98f3-449c-a7b3-48c2754e1267` contains 47 genuine source-supported fields with typed entity URLs, timestamps and reviewed policies. Repeated facts submission reused it before enrichment; afterward compatible current AI report reuse is allowed while the original facts URL remains immutable. Actual JSON shapes matched fixtures: recording IDs, ordered artist-credit arrays, nullable length, linked releases/groups and nested work/artist relationships. Search date samples and detailed lookup samples differed legitimately; both retain their source scope. No restricted tags, annotations, search scores, artwork, audio or lyrics were retained.

Availability limitation: the first uncached live request returned transient 502; a later bounded manual attempt and campaign succeeded. Subsequent ten-result Music UI requests returned 502/503 with Retry-After. Pauses were honored without automatic retries. The browser completed using its normal three-result page-size control and the genuine metadata already retrieved by Java's cache; this does not claim the upstream service recovered. The final additional Open Library smoke returned title 502, author 502 and ISBN 200. Its successful actual browser title search and all deterministic Books regressions passed. These transient live failures remain disclosed; no provider uptime or exhaustive query coverage is claimed.

## One actual Music inference

The existing owner-confirmed Free plan and private flags were retained; authenticated model availability passed again on December 2. No account/billing change or paid fallback occurred. **One** actual Music inference was made (campaign maximum three) through Java's normal durable job, eligible snapshot and shared persistent quota. No inference was retried.

Job `4dbaa61a-dbb5-45c1-8357-4d20f9cfe16a` published Music report `ce3dbcb2-e2db-4a63-a76c-147cce84e044`, version 2, AI_ORGANIZED, prompt music1/model openai/gpt-oss-20b. Eight core contextual credit fields were eligible; the deterministic four-entry input comprised two recording producers and two composition composers, retaining full scoped values. Groq selected all four in that order. Accepted ordered-ID SHA-256: `edf991e9d9e23180939d6ca03e7a6fddbb75db59f6670856836a1eea9e07231d`. All 47 published claim values were compared with original persisted source evidence and matched.

Actual provider usage: **962 input + 210 output = 1172 total tokens**. Shared historical totals are now **3025 input + 1105 output = 4130 tokens** across three requests (two prior Book calls plus one Music call). The local ledger has three SUCCEEDED reservations; SUCCEEDED alone would not prove nonempty selection, so completed publication and selection digest were checked separately. Report reload and explicit enrichment returned HTTP 200 with the same report and no fourth reservation. There was no extra inference to improve presentation or screenshots.

Implementing-agent relevance review: the selected production and composition credits are useful attributed catalog context. This is evidence organization, not music interpretation, audio analysis or independently reviewed semantic accuracy. No mood, listening suggestions, genre, lyrics or celebrity association was inferred.

## Automated checks and genuine browser evidence

Post-review target/result counts are 174 backend unit/provider/evaluation tests, 44 real PostgreSQL tests, 21 frontend tests and 36 full-stack browser tests. The final complete-suite result is recorded below after completion. The original 40 book synthetic AI cases remain unchanged; 40 new Music cases add 16 accepted contract selections/abstentions and 24 rejected outputs. These are synthetic contract outcomes, not human accuracy scores.

Tests cover exact identities, concurrent repeated selection, distinct same-title recordings/compositions, scoped sources, cross-category FK rejection, transactional rollback, shared quota contention, existing recovery/fencing guarantees, literal Unicode/reserved queries, bounds, redirects, malformed collections, timeout/503 pauses and controlled cache reuse. Browser journeys use actual Java and disposable PostgreSQL against synthetic provider HTTP, plus fixture-only synthetic AI. The explicitly API-mocked Book failure case remains labeled; no normal CI calls live providers or requires keys.

The genuine normal-stack Music browser journey selected the exact live candidate, opened persisted details, followed source links, inspected the immutable facts report, reloaded/reused compatible reports and opened the historical Book report. Fifteen home/book-search/music-search/details/facts accessibility scans passed across desktop 1280×800, tablet 768×1024 and mobile 390×844, with no horizontal overflow. The genuine AI report additionally passed desktop/mobile axe, keyboard-to-source, selection-digest and cache checks. A mobile detail layout refinement was recaptured and checked at all three sizes. Screens use source-supported metadata and original CSS artwork; no third-party images or contact details.

Screenshot families under `docs/screenshots/`: `week3-home-live-*`, `week3-book-search-live-*`, `week3-music-search-live-*`, `week3-music-details-live-*`, `week3-music-facts-live-*` (desktop/tablet/mobile), plus `week3-music-ai-live-*` (desktop/mobile): **17 genuine images**, distinct from historical fixture screenshots.

## Separate skeptical engineering/security review

The implementing agent performed a distinct post-implementation review of identity, migration, concurrency/rollback, credit scope, licensing, strategy/fingerprint compatibility, persistent quotas, immutable publication, resources, API behavior, security, accessibility and documentation. This is not independent human approval or a penetration test.

| Severity | Finding and resolution | Evidence |
| --- | --- | --- |
| Medium | Music pacing could hold a monitor during sleep and delay Retry-After publication; release the monitor and recheck backoff before admission | Concurrent regression proves a waiting caller makes no second HTTP request after an in-flight 503 |
| Medium | Optional Music collections needed explicit array validation | Malformed relations/releases fail closed; provider regressions |
| Medium | Foreign/scoped Music sources needed database enforcement | Typed category/composite FKs, linked-entity source trigger and scoped credit trigger; foreign-source/category/rollback tests |
| Medium | Music report release fields shared a broad group, obscuring exact title/date associations | Group by exact entity source URL; regression verifies separate release dates stay with their source |
| Low | Different recordings can encounter shared release groups in opposite order | Consistent sorted UUID insert order; existing atomic concurrency coverage and distinct same-title persistence regression |
| Low | Shared controls/privacy copy and mobile title layout needed category-aware wording and presentation | Updated Books/Music controls/disclosures; keyboard, responsive, axe and visual checks |

No unresolved critical, high or material medium findings remain. Private-value comparison scans repository files and ignored local audit logs/results in memory without printing values; configured contact, key and private password were absent outside owner-only ignored .env. Final scan/staged artifact checks are repeated before commit. Backups, volumes, env, logs, targets and node_modules are excluded. No unrelated changes, deployment, visibility/license choice, billing upgrade or Week 4 work is included.

Remaining limits: small provider/model sample; transient live upstream failures; sampled/incomplete release history; missing credits remain absent; no automatic Music Wikidata matching, tags/genre storage, audio/lyrics/artwork, mood or unsupported recommendations; no human semantic quality measure, production penetration/capacity test or multi-instance provider pacing. Week 4 planning can use this verified architecture; no Week 4 implementation is authorized here.

Final local execution on 2026-12-02: `./scripts/verify.sh` exited 0 after the separate review. Privacy comparison passed across 245 repository/local audit files without exposing values. Genuine captures were visually inspected; source-specific report grouping and the mobile title/touch target were refined and rechecked. V1/V2 and locked dependencies are unchanged. New private-main commit and hosted CI verification follow this local checkpoint.

## Hosted publication verification — 2026-12-02

Implementation commit fc9bbda3170c133ae957dbd027e16f2df34b1aaf was pushed normally to private main. GitHub Actions run [46906315305](https://github.com/Aqyn97/ShapShan-AI/actions/runs/46906315305) completed with success; all required verification stages passed. Repository visibility remains private; there is no deployment workflow or public deployment. This documentation follow-up records the observed result and changes no application code. Its final remote SHA and subsequent hosted run are checked after push and returned in the final report, avoiding a self-referential commit hash.

Owned Java/Vite and only Compose project shapshan-ai's database service are stopped; ports 8081, 5173, 55432, 55433 and 18082 were confirmed closed. The named shapshan-ai_shapshan-data volume and private recovery archive remain preserved. No quota/history reset, unrelated service stop or extra Music inference occurred.
