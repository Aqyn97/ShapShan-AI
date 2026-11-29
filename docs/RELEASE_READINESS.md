# Week 1 release readiness

Verification date: **2026-11-29**, Asia/Almaty.

## Status

**Week 1 implemented with external verification pending.** Deterministic full-stack implementation is verified locally. Live provider smoke awaits an operator contact User-Agent, requested from the owner. No live-provider readiness claim is made. All required deterministic local checks passed. The implementation was published to private main at `19f69e11cb80b2cccf262e28edcc337b61168642`. Hosted CI results remain unverified: the connector exposes PR-triggered workflow listings, its commit status response was empty, and the browser was signed out of this private repository. No successful hosted run is claimed.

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
- [ ] Run separately identified live Open Library smoke with operator contact configured.
- [x] Commit/push verified changes and inspect hosted GitHub Actions access (results unavailable; unverified).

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
| Live Open Library | `python3 scripts/live-smoke.py` | not run; contact configuration pending |
| Hosted Actions | `.github/workflows/ci.yml`, connected commit statuses, browser Actions page | results unverified; push-workflow listing unavailable through connector and browser signed out |

Browser suite: five cases per viewport use the actual Java backend, PostgreSQL and a synthetic upstream; one case per viewport mocks the API failure response. These are not live Open Library tests. Playwright device profiles emulate Chromium viewports, not real-device or Safari verification. Headless screenshot assets in docs/screenshots are genuine renders; the details data is synthetic.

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

Operator contact and live smoke remain outstanding. A future public release needs policy registration review, project licensing/visibility decisions, HTTPS same-origin hosting, network egress enforcement, frontend static security headers, distributed abuse design and retention/refresh operations. These are not claimed as deployed controls. No production deployment, music integration, paid inference, AI jobs or report tables exist.

## Publication evidence

- Repository: https://github.com/Aqyn97/ShapShan-AI (private).
- Implementation commit: `19f69e11cb80b2cccf262e28edcc337b61168642`, main; initial history preserved.
- Push succeeded. `git ls-remote origin refs/heads/main` returned the same implementation SHA and `git rev-list --left-right --count HEAD...origin/main` returned `0 0` immediately after that push.
- This subsequent documentation update records those observations; consult current Git history for its own commit SHA. No force push, branch deletion, visibility change or public deployment was performed.
