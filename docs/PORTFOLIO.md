# Portfolio and interview preparation

See [INTERVIEW_GUIDE.md](INTERVIEW_GUIDE.md) for the source walkthrough, twenty implementation-specific questions and five independent exercises. The dated [final acceptance audit](FINAL_ACCEPTANCE_AUDIT.md) separates current verification from historical release evidence.

## 30 seconds

“ShapShan AI helps guests discover exact books and recordings and inspect source-linked explanations. It is a Java 21 modular monolith with React and PostgreSQL. Its main engineering work is identity integrity, durable research with lease fencing, immutable provenance and bounded optional AI. It is a locally verified release candidate, not a public production service.”

## Two minutes

Discovery uses bounded Open Library/MusicBrainz adapters, while PostgreSQL uniqueness keeps works, editions, recordings, compositions and releases distinct. Research admission produces an immutable snapshot and durable job. Two workers acquire jobs atomically; leases allow recovery and fence checks reject stale publication, including expiry during the final transaction. Reports preserve original source values and composite foreign keys prevent evidence from another item/category.

AI only selects/orders eligible evidence IDs. Java validates membership/schema and renders facts and original contextual units. Optional inference uses one persistent Books/Music quota ledger and never retries an already reserved uncertain call. Reports remain useful without AI and during provider outages. The production image serves compiled React and the API from one origin; a separate TLS PostgreSQL test verifies real persistence across restart.

## Five decisions

1. Modular monolith: one deployment and transaction boundary without unnecessary distributed services.
2. PostgreSQL durable queue: authoritative concurrency, leases, audit and relational constraints without a broker.
3. Exact provider identities: titles never merge works or performances; scopes remain explicit.
4. Immutable snapshots: new corrections/versioned policies preserve historical attribution.
5. Constrained optional AI: preserve source values and reject unsupported generation; no paid fallback.

## Five real defects found and corrected

- Prior MusicBrainz local limiter held a monitor while waiting, delaying publication of an in-flight pause; wait/recheck regression protects it, now extended to persistent coordination.
- Process-local provider pacing could not coordinate deployment overlap; V4 PostgreSQL admission and shared pause/restart tests replace it.
- A large contextual unit could exhaust the existing bounded inference envelope; selection now budgets whole twice-encoded units without truncating source values, with regression coverage.
- A feedback select's implicit label included option text, breaking exact accessible-label lookup; explicit label binding is covered by real browser feedback journeys.
- New contextual snapshot values initially omitted identity/revision review metadata; publication now preserves those fields with an integration regression.

These are repository findings, not a claim of personal unaided authorship. See release review for classification and actual verification.

## Explain the difficult boundaries

Concurrent selection uses uniqueness plus ON CONFLICT; checks alone are not identity authority. Queue acquisition and publication are short transactions, provider calls are outside them, and publication rechecks the fence at the end. Reservation-before-transmission protects cost limits, but external inference is not exactly once; UNKNOWN remains consumed. Provider pause state survives restart; no broad multi-instance capacity claim follows from a shared-database test.

## Honest limitations and future work

The contextual library covers 10 books/2 recordings; original wording is agent-reviewed and independent human semantic review is pending. No generated literary criticism, plot reconstruction, mood/audio analysis, comprehensive history or measured factual accuracy rate. Provider availability varies. Public hosting, account terms, registration, privacy operations and external HTTPS validation remain owner gates. No stable v1.0.0 or public URL is claimed.

Priorities after this checkpoint: human usefulness review and corrections, broader legally reviewed context, dependency maintenance, approved external hosting verification and measured real hosted capacity. Do not add infrastructure merely for a CV keyword.

## CV wording supported by repository evidence

- “Built an agent-assisted Java/React/PostgreSQL Books and Music research application with exact canonical identities and field-level provenance.”
- “Implemented durable PostgreSQL research jobs with atomic acquisition, leases, fenced publication and immutable report snapshots.”
- “Constrained optional AI to validated evidence-ID organization with persistent quotas and facts-only fallback.”
- “Verified a non-root full-stack container with HTTPS, verified PostgreSQL TLS, restart persistence, browser journeys and accessibility scans.”

Use actual final test counts from RELEASE_READINESS.md. Do not claim production users, commercial scale, public deployment, independent human accuracy or solely handwritten implementation.

Recommended repository description: “Source-linked Books and Music understanding with Java, React, PostgreSQL and constrained optional AI.” Suggested topics: java, spring-boot, postgresql, react, typescript, provenance, musicbrainz, open-library. Website remains blank until a real approved public URL exists; metadata/visibility/license changes need owner approval.
