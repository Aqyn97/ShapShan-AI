# Security

ShapShan AI is a locally verified release candidate. No public deployment, penetration test, zero-vulnerability guarantee or production security certification is claimed.

Report vulnerabilities privately to the repository owner through GitHub private reporting if available or an owner-approved private channel. Do not post credentials, operator contact or exploitable private details in issues. No contact address is invented here.

Production configuration rejects unsafe database TLS and fixture profiles before connecting, serves a restrictive CSP and requires a separate database/HTTPS origin. The image runs non-root with bounded resources. Exact identities, immutable evidence, fence checks, private bounded feedback and persistent quotas protect integrity. See docs/THREAT_MODEL.md, docs/DEPLOYMENT.md and docs/OPERATIONS.md for controls, recovery and residual limits.

AI is disabled in repository defaults; enabling it requires privately configured credentials and explicit Free-only account confirmation. Never commit `.env`, dumps, volumes, private logs, prompts or keys. Pattern checks supplement manual diff/privacy review. npm/Java advisory checks are point-in-time evidence, not comprehensive vulnerability coverage. Docker Scout currently requires account sign-in; container/OS scan coverage remains a release limitation. Maintain dependencies and review hosting logs, TLS, egress, proxy and retention settings before public use.
