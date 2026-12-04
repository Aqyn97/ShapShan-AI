# Decisions — 2026-11-29

## Week 4 decisions — 2026-12-04

- Explain with original, source-scoped units and Java templates; retain the evidence-ID AI contract instead of adding unverifiable prose. Smaller verified coverage is preferable to invented plot/mood/context.
- Persist provider admission/pauses in existing PostgreSQL, without network transactions or new distributed infrastructure. Retain conservative default pacing and explicit outages; do not claim general production scaling.
- Add private enum-only feedback, bounded persistent admission and manual retention/correction SQL rather than accounts/admin UI.
- Serve compiled React and API from one non-root Java image with fail-closed production TLS/configuration. Test locally against separate TLS PostgreSQL; public deployment remains a separate authorization gate.
- Ship only two reviewed public demo snapshots, never the development dump, private quota/client history or invented AI outputs. Seed facts through the real persistence/research workflow; view does not infer.
- Prepare 1.0.0-rc.1, preserve earlier histories and keep no project license grant. Consider Render Free + Neon Free only after current owner account/terms/quotas and external HTTPS validation. No stable tag or public URL yet.

## Historical Week 1–3 notes

The following sections preserve the earlier milestone design and observations. Current Week 4 contracts above supersede their planned production/pacing statements.

1. **Java 21 modular monolith.** One understandable deployable, low local resource consumption, clean feature boundaries. No speculative service layers or empty modules.
2. **Supported maintenance dependencies.** Boot 4.1.3 is selected instead of the newest 4.2 feature line. Boot 3.5 is outside OSS support. Java 21 remains supported by 4.1. Springdoc 3.2.1 matches Boot 4; Jackson 3 is used consistently. TypeScript 5.9.3 satisfies typescript-eslint's supported range; ESLint 10 requires React Hooks plugin 7.1.1. Exact npm dependencies are locked.
3. **PostgreSQL 17.12 and Flyway.** Supported PostgreSQL 17 has an upstream support window through 2029. JPA handles canonical reads; parameterized JDBC expresses `ON CONFLICT` and precise provenance writes without ORM race workarounds. Hibernate only validates.
4. **Exact provider identity over fuzzy merging.** Same titles remain distinct. An ISBN suggests an edition, while its provider work references determine selectable work candidates. ISBN-10 is checksum validated and converted to equivalent 978 ISBN-13; 979 ISBNs remain ISBN-13. Duplicate catalogue ISBNs do not merge work identities.
5. **Immutable snapshots.** Selecting a persisted work returns its original canonical values and can attach a new exact edition. Provider cache expiry does not rewrite the snapshot. Refresh/version history is a future explicit operation. Author snapshots are shared by exact author ID with their original retrieval time.
6. **Factual data only.** No covers, descriptions, text or lyrics. Original CSS book artwork avoids unresolved artwork rights. Open Library's licensing page does not guarantee clearance for every contribution or jurisdiction. Project code has no selected open-source license.
7. **Caffeine plus durable canonical metadata.** No database provider-cache table. Short-lived bounded in-memory caches coalesce identical keys; errors are not successful cached values. Restarts invalidate caches.
8. **Guest mutations.** No user session or authority-bearing cookies. JSON plus a custom header and no CORS prevent browser cross-origin selection; fetch metadata additionally rejects cross-site requests. This is not authentication. Direct clients remain subject to rate and concurrency bounds.
9. **No deployment.** Vite proxies to loopback Java locally. CI performs deterministic verification only.

Sources verified on 2026-11-29: [Boot 4.1 requirements](https://docs.spring.io/spring-boot/4.1/system-requirements.html), [Boot 3.5 end of OSS support](https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/), [Springdoc](https://springdoc.org/), [Vite requirements](https://vite.dev/guide/), [Node releases](https://nodejs.org/en/about/previous-releases), [PostgreSQL support](https://www.postgresql.org/support/versioning/).

## Week 2 decisions — 2026-12-01

- PostgreSQL queue avoids another broker and survives application restarts. Delivery is at least once for local processing; fencing and atomic unique publication prevent stale/double reports. External inference is not exactly once: ambiguous calls stay charged to the local ledger and are never automatically repeated.
- Work-level reports aggregate the selected work's persisted editions. Snapshot fingerprints include eligible evidence values, IDs, categories, policy and retrieval times plus schema/prompt/validation versions. Enrichment requests have an hourly cooldown identity; cached compatible AI-organized reports are reused. No page load triggers inference.
- Groq `openai/gpt-oss-20b` was selected from official model/structured-output documentation on 2026-12-01. The output contract is evidence IDs only, with local unknown-field/type/duplicate/membership checks. This permits semantic preservation by rendering original values and omits unreliable free-text fields.
- Local limits do not prove the provider account is free. Both AI_ENABLED and AI_FREE_ONLY_CONFIRMED plus a privately configured GROQ_API_KEY are required. No account upgrade, payment setup, alternate model or paid fallback is implemented. Owner Free-plan confirmation and private configuration were supplied for the final follow-up; live acceptance observations are recorded in RELEASE_READINESS.md.

- Final live follow-up uses compact typed inference evidence rather than duplicating attribution metadata. The first real call abstained; prompt version 3 clarifies attributed fact-sheet organization without changing evidence eligibility or response validation. Safe count/digest/usage audit metadata permits publication checks without retaining raw prompts or responses. Client admission limits remain unchanged during verification.

## Week 3 decisions — 2026-12-02

- Extend the existing root with category-specific details rather than a second canonical catalog or research engine. Recording MBID is unique authority; titles, artists, compositions, albums and remasters cannot override provider identity. Reject redirects/different returned IDs until explicit current selection; no identity rewrite.
- Preserve V1/V2 and original book fingerprints. Add V3 and typed composite FKs/triggers; prove populated upgrades before a private development backup and normal migration. Historical book routes/UUIDs/claims and quota history remain preserved.
- Store narrow CC0 core snapshots; omit supplementary tags/genres/ratings/annotations/search scores and all third-party artwork/audio/lyrics. Credit scope is a first-class relation, with complete normalized qualifiers. Album production does not establish recording production.
- Bound selected traversal to embedded work relations plus two sampled release lookups. A partial release outage cannot erase valid recording facts; label incomplete coverage. Do not infer earliest dates. No recursive graph crawling or discovery N+1 calls.
- Reuse one MusicBrainz client limiter across discovery/collection; retain separate Open Library control. Two callers and one-second pacing suit the local machine. Multi-instance provider pacing remains future infrastructure work.
- Keep one queue, workers, immutable reports, fencing and quota ledger. Category-specific context and prompts remain small branches, not a generic plugin framework. AI only orders eligible IDs and can abstain; no music analysis or unsupported mood/listening recommendations.
- Investigate exact Music Wikidata identifiers but defer automatic item matching until recording-versus-composition semantics are verified for that contract. No fuzzy matching or invented context to satisfy live AI acceptance.
