# Contributing

The repository is public (confirmed through GitHub on 2026-12-14) and has no project license grant. Discuss contributions with the owner before redistributing any code. Third-party dependencies retain their own licenses.

Read AGENTS.md, docs/ARCHITECTURE.md and docs/THREAT_MODEL.md. Keep changes focused and provide a reproducible trigger, resulting behavior and relevant checks in the review description. Use Java 21 and the Node version in .nvmrc. Required verification is `./scripts/verify.sh`; first install Playwright Chromium as described in README.md. Docker must be available. A skipped or unavailable mandatory check is a blocker, not a pass.

Normal CI uses synthetic provider responses, never live Open Library or AI credentials. New migrations must be additive after release. Do not edit an applied migration. Record any public contract or policy change in the corresponding documentation.

Week 4 production verification is separate: build `shapshan-ai:1.0.0-rc.1` and run `python3 scripts/production-check.py`. Optional `python3 scripts/e2e.py --performance` measures only disposable fixture traffic; never load-test live providers. Follow docs/OPERATIONS.md for backup/restore and preserve V1–V3. New contextual units require exact identity, genuine support, permission dimensions, scope/version/review and honest human-review status. Never mutate a published unit under the same version. Public services, visibility and licensing need owner authorization.
