# Security

The [2026-12-14 acceptance audit](docs/FINAL_ACCEPTANCE_AUDIT.md) records fresh checks and fixes for inherited SQLite OS-library advisories and a development-only minimatch advisory. Earlier scan results below describe their stated dates and scopes.

ShapShan AI is a locally verified release candidate. No public deployment, penetration test, zero-vulnerability guarantee or production security certification is claimed.

Report vulnerabilities privately to the repository owner through GitHub private reporting if available or an owner-approved private channel. Do not post credentials, operator contact or exploitable private details in issues. No contact address is invented here.

Production configuration rejects unsafe database TLS and fixture profiles before connecting, serves a restrictive CSP and requires a separate database/HTTPS origin. The image runs non-root with bounded resources. Exact identities, immutable evidence, fence checks, private bounded feedback and persistent quotas protect integrity. See docs/THREAT_MODEL.md, docs/DEPLOYMENT.md and docs/OPERATIONS.md for controls, recovery and residual limits.

AI is disabled in repository defaults; enabling it requires privately configured credentials and explicit Free-only account confirmation. Never commit `.env`, dumps, volumes, private logs, prompts or keys. Pattern checks supplement manual diff/privacy review. npm/Java advisory checks are point-in-time evidence, not comprehensive vulnerability coverage. Docker Scout required sign-in; a checksum-verified temporary Trivy scanner was used instead for local runtime OS scanning. Seven unique high/medium advisories in the base image were resolved with exact Alpine package pins; the final December 4 scan found no known advisories in the 73-package local arm64 runtime OS scope. See docs/WEEK4_VERIFICATION.md for final observed scope/results. Maintain dependencies and review hosting logs, TLS, egress, proxy and retention settings before public use.
