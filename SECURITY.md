# Security

This milestone is intended for local development. No public deployment or production security certification is claimed.

Report vulnerabilities privately to the repository owner through GitHub private reporting if available, or a private owner-approved channel. Do not post credentials or exploitable private information in issues. No contact address is invented here.

See docs/THREAT_MODEL.md for controls and residual limitations. Never commit `.env`, database volumes, query logs or keys. The application has no AI credentials. `scripts/check-repository.py` performs bounded pattern and artifact checks; manual diff review remains required. Dependency versions and security advisories need ongoing maintenance.
