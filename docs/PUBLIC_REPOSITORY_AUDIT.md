# Public repository readiness audit — 2026-12-04

Current-state note (2026-12-14): GitHub now reports this repository as public. The private-state statements below describe the December 4 inspection, not its current visibility. This acceptance audit made no visibility change. See [FINAL_ACCEPTANCE_AUDIT.md](FINAL_ACCEPTANCE_AUDIT.md).

Reviewed approved implementation `d087580e41920aaf7fa7c5a3399978f9538913c8` and the narrowly scoped preparation diff. Repository remains private. No visibility/license/tag/release/deployment mutation or history rewrite was performed. Final preparation commit and hosted result are checked after publication to private main.

## Git history and private data

Remote enumeration found only `refs/heads/main`, no tags and no published GitHub releases. A fresh fetch confirmed non-shallow history. The initial history contained **12 commits**. The scan inspected **all 722 local objects** (12 commit, 258 tree, 452 blob; 27,030,710 bytes), including local non-published Codex refs/unreachable objects; 587 objects were reachable from publication refs. Every committed tree/path was enumerated, including deleted/renamed files. Commit metadata was included in the byte-level audit.

- Configured real operator contact, database password and API key were compared in memory with all objects; **no match**, with no values printed.
- A checksum-verified temporary **Gitleaks 8.30.1** scanned `--all --full-history`: 12 commits, **zero findings**. No blanket allowlist, ignored required failure or Git history rewriting was used.
- An additional signature/credential-URL scan flagged one invalid synthetic URL in `ProductionSettingsTest`; it deliberately tests production rejection and is not an actual credential. Two email-like binary byte patterns were PNG compression coincidences, not displayed email.
- Local macOS Vision OCR inspected **all 70 historical PNG objects**: zero configured private-value matches and zero email candidates. No screenshots were uploaded for OCR.
- Full historical paths contained no real `.env`, database dump/backup, private key/configuration, build output, database volume, downloaded book/audio/font payload or restricted-media file. `.env.example` is a deliberate placeholder-only exception.
- Published factual review data is limited to source-linked metadata and original templates for approved public identities, without jobs, client hashes, quota records, raw prompts or unrestricted provider payloads. Source/fixture fields and original CSS/SVG screenshot assets were inspected; no third-party book jackets, lyrics, book passages or audio are included. Attribution does not establish source truth or blanket content rights.

The new notices file preserves public upstream copyright contacts verbatim. Those published upstream notices are separate from the private operator contact and must not be stripped as though they were leaked application secrets. A project license remains unselected.

## Other publication surfaces

The API also confirmed zero issues, pull requests and forks, with Wiki, Discussions and Pages disabled; description/homepage are unset. The API reported zero releases/assets and one unexpired `verification-diagnostics` Actions artifact. Its **24 files** (467,416 uncompressed bytes) were privately downloaded and inspected: zero configured private matches and zero findings in a separate redacted Gitleaks directory scan. The workflow upload list includes only backend test reports/browser diagnostics, not `.env`, `.local`, dumps or backups. Existing diagnostics were not deleted or made public by this audit. No deployment workflow consumes operator credentials.

The production image's metadata/history contained no configured private values. Docker input exclusions cover `.git`, `.local`, environment files, private directories and build output. Dockerfile copies the backend/frontend source and their compiled artifacts, not the development database. The frontend does not inject the backend environment into its bundle; the API is same-origin. The reviewed example JSON seed is separate from the owner's database and creates normal facts-only reports with zero AI reservations in a clean database.

The private development `.env` remains ignored/0600. Both recovery archives and audit material remain under ignored private local directories; the named PostgreSQL volume is not a Git object or deployment input. GitHub source archives contain tracked files, not the working folder's ignored data. Do not manually upload a workspace ZIP, `.local`, dumps, runtime env files or private dashboard captures as release assets.

## Necessary release packaging correction

The prior frontend build had no shipped complete dependency-license file. Public redistribution requires preserving the applicable third-party notices regardless of the original-code license choice. Preparation adds `frontend/public/THIRD_PARTY_LICENSES.txt`, copied verbatim from the 12 non-development locked dependency entries (including types-only entries for completeness), with a build-time drift check and a compiled-JS pointer. The production harness verifies the served plain-text notice, its required contents and the pointer. This changes legal packaging only, not the application design or project licensing.

The Render environment example contains only placeholders and public AI/provider-disabled defaults. The local production harness verifies nested `${RENDER_EXTERNAL_URL}` resolution, hostname-verified PostgreSQL TLS, real prepared facts reports, zero inference and persistence after restart. These local observations do not establish account eligibility, provider approval, public HTTPS or hosted capacity. See PUBLIC_RELEASE_PREPARATION.md for the exact owner gates, including Open Library's single-IP condition versus shared Render egress.

## Scope and outcome

No private-disclosure/history blocker was found in the inspected history, objects, screenshot text, image metadata or existing CI artifact. The notice-packaging issue is fixed and verified before committing. Source-pattern/OCR scans cannot prove the absence of every possible secret or copyright issue. Server-only deleted objects, other people's clones and future uploads cannot be exhaustively enumerated from this checkout; no clean-slate/history-deletion guarantee is claimed.

Public exposure still requires explicit owner authorization, the owner's actual hosting/billing/terms checks, provider compliance decisions and real human semantic review. No independent human review, project license selection or public deployment is implied by this audit.

A separate skeptical engineering pass reviewed the final preparation diff against identity, transaction/concurrency, provenance, provider failure, security, accessibility and documentation requirements. It makes no schema, canonical identity, queue, inference or provider-call changes. The material notice-packaging finding is corrected; no unresolved critical, high or material medium engineering finding was identified in this diff. Owner-dependent launch gates remain explicit and are not counted as completed review or deployment.

## Preparation validation observed

On December 4 the complete local suite passed: 194 backend unit/provider/evaluation, 52 PostgreSQL integration, 24 frontend and 45 browser tests (315 across those categories; the 80 synthetic contract cases are included in backend counts). Type checking, ESLint, formatting, locked frontend build, wrapper, artifact/pattern and whitespace checks passed. A deliberate temporary notice-file modification was rejected by the build check and restored before verification. The exact production image then passed isolated local HTTPS/TLS PostgreSQL, Render-origin placeholder resolution, plain-text license availability, compiled-JS notice pointer, six viewport/source/accessibility scenarios, zero AI reservations and report persistence after restart. No live inference was requested by this preparation.

A source-export candidate containing all 229 tracked/non-ignored files was scanned separately with redacted Gitleaks: zero findings; exact configured private-value comparisons also passed. The upstream license contacts were reviewed as required published notices. Final staged/current-history checks and hosted CI are inspected after the preparation commit, without using an impossible self-referential commit hash in this file. Public exposure remains gated by the runbook's owner decisions.
