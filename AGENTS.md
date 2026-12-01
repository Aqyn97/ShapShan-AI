# Engineering rules

- Preserve the Java 21 modular monolith, React/TypeScript, PostgreSQL and guest access. Books precede Music. Week 2 adds durable research; no paid AI fallback, authentication, microservices or Music integration.
- Use constructor injection, explicit DTOs, package by feature, clear names and narrow transactions. Do not expose entities, use Lombok, raw HTML, arbitrary outbound URLs or title-based identity merging.
- Flyway alone manages schema. Hibernate validates. PostgreSQL uniqueness is authoritative; never depend on check-before-insert. Keep provider calls outside database transactions.
- Provider identifiers and user input require bounds. Preserve the host allowlist, time/size limits, conservative rate control, transient error distinction and evidence for every persisted factual value. Do not log queries, IPs, credentials or private payloads.
- Verify meaningful changes with backend `./mvnw verify`, frontend type checking, ESLint, Vitest and build. Run `scripts/e2e.py` for journeys spanning actual Java and PostgreSQL. Never replace PostgreSQL with H2 or suppress required failures.
- Perform a separate skeptical review after implementation: identity, rollback/concurrency, provenance, provider failure behavior, security, accessibility and documentation. Classify and fix critical, high and material medium issues with regression tests before publication.
- Update relevant docs when contracts, schema, limits or behavior change. Label planned, verified, unverified, fixture and live behavior distinctly. Record actual verification dates and outcomes.
- Inspect the complete diff and remote identity before committing. Stage only reviewed task files; run wrapper, secret/artifact and whitespace checks. Commit/push only after required checks pass. Preserve history; never force-push. Do not alter visibility or choose a license without owner approval.
- No unrelated modifications, deployments, money, real credentials, build output, logs, environment files, database volumes or third-party copyrighted artwork in Git. Maven Wrapper's upstream license notices must remain intact.

- Research publication must recheck the lease/fence at the end of the short publication transaction. Never retry an AI call with an existing quota reservation, including UNKNOWN outcomes. Keep reports/snapshots/claims immutable and cross-content FKs intact. Inference requires explicit private free-only confirmation and eligible contextual evidence; Open Library storage permission alone is insufficient. Fixture AI wiring must remain restricted to the fixture profile.
