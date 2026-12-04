# Week 2 research pipeline

## Week 4 constrained contextual rendering — 2026-12-04

```mermaid
flowchart LR
  Source[Exact-ID permitted structured facts] --> Units["Original reviewed contextual units<br/>statement IDs / scope / revision / policy"]
  Units --> Snapshot[Immutable snapshot]
  Snapshot --> Eligibility[Category + permission + whole-unit byte budget]
  Eligibility --> Optional[Optional Free AI selects IDs only]
  Optional --> Validator[Strict schema / membership / no foreign IDs]
  Snapshot --> Java[Java original values + templates]
  Validator --> Java
  Java --> Report[Immutable report / sources / missing information]
```

The model contributes ordering/selection of eligible evidence; Java appends the original factual values and renders contextual text from source-approved units. Free-text generated explanations remain disabled. Overview, ideas and suggestions are supplied only for exact supported identities. Unsupported plot, mood, genre or meaning stays absent. Suggestions are labeled project-authored editorial opinion; source-supported does not imply human truth verification.

Context is added before submission's snapshot/cache lookup, preserving old snapshots and allowing a compatible new version. View/reload never enriches or calls AI. Complete units are prioritized and budgeted at 2,000 twice-encoded bytes (maximum four) within the unchanged final 3,500-byte provider request guard; oversized units are omitted, never truncated. The complete original facts remain in reports regardless of the AI subset. No reservation is reused, including UNKNOWN. The same shared quota ledger and existing cooldown apply to Books and Music.

## Historical Week 1–3 notes

The following sections preserve the earlier milestone design and observations. Current Week 4 contracts above supersede their planned production/pacing statements.

Explicit submission → atomic admission/snapshot → durable queue → leased context collection → immutable input snapshot → optional reserved AI selection → local validation → atomic publication/current pointer.

Facts-only mode is mandatory and works with no key. AI_ENABLED=false by default. The only approved model is openai/gpt-oss-20b at the fixed Groq chat-completions endpoint. AI_FREE_ONLY_CONFIRMED must be explicitly true and GROQ_API_KEY privately configured. No paid/model/provider fallback exists. AI and Wikidata are independent optional capabilities.

Java owns all facts and citations. The model can only select/order allowed contextual evidence UUIDs; no quotes, plots, themes, prose, URLs or metadata proposals are accepted. The output has exactly one evidenceIds array, at most 20 unique eligible IDs. Bibliographic storage eligibility alone never grants inference eligibility. Unknown IDs, duplicates, unsafe/schema-changing fields and invalid JSON fall back to facts-only. This constrains unsupported output; it does not guarantee source truth.

Two workers, one reserved AI request at a time, one AI reservation per job, 20 per UTC day, at least one minute between reservations, 20 pending jobs, five new jobs/client/hour. Input is conservatively estimated at 4000 tokens and the complete encoded request is capped at 3500 UTF-8 bytes; output maximum 1000 tokens, response 64 KiB, connect timeout 3 seconds and response timeout 8 seconds. These limits may only be reduced via typed approved configuration. Provider reported token usage is reconciled when available. UNKNOWN calls continue counting; neither timeout nor crash triggers a second inference for that job. Retry-After pauses persist in PostgreSQL. No raw prompt or provider response is stored.

Lease recovery is bounded to three acquisitions. No network call holds a database lock. Source fetching can repeat; external AI execution is not claimed exactly-once. Report, claim and snapshot history is immutable. Facts-only reports can be explicitly enriched after the hourly cooldown; old reports remain readable. New inference never starts just because a report is opened.

Published headers are read from the immutable evidence snapshot, so later canonical corrections do not rewrite report history. Network errors pause frontend job polling until an explicit status retry. Terminal failed facts requests keep their deduplication identity; the explicit hourly enrichment action offers a new bounded attempt, or an operator can investigate the recorded safe failure. No guest deletion/reset endpoint exists.

## Final live acceptance follow-up — 2026-12-01

The owner explicitly confirmed the Groq organization is on the Free plan and privately configured the key. Authenticated GET /openai/v1/models confirmed openai/gpt-oss-20b is active for that key. This is owner billing attestation plus an authenticated model-availability check, not an independent billing audit. The ignored owner-only .env enables the approved flags; repository defaults remain disabled.

Real evidence preflight exposed duplicated attribution in inference input: reconstructed full DTO requests for OL45804W and OL59800W measured 3903 and 3825 bytes against the existing 3500-byte bound. Compact typed input now sends only evidence ID, field, full value and category. Source URL/policy/retrieval/eligibility remain in the immutable snapshot and server eligibility checks. Qualifiers and references are retained in full; no value truncation or eligibility relaxation occurs. Fixture regressions verify exact value preservation, unchanged byte limits and rejection before transmission for oversized input.

Prompt version 3 specifies ordering attributed context/classification for a book fact sheet, including identifier/date statements, with abstention when no entry is useful. It does not ask for plot, themes or literary prose. Schema and validator remain version 1; the generation fingerprint includes the new prompt version, preserving earlier reports.

Safe validation audit events contain only job UUID, selected count, a digest of accepted ordered IDs and provider-reported numeric usage. Compare the first selected-count claim IDs to that digest to verify the published model selection. No raw response, reasoning, prompt, key, contact or evidence text is logged. A validated selection audit does not itself prove publication: also check completed job/report identity.

Provider-reported input/output usage remains persisted in the quota ledger. Total tokens are preserved in the safe audit when supplied; missing totals are not invented. Negative or inconsistent usage is rejected. Known pre-transmission and explicit rejection statuses are marked REJECTED; HTTP 408, uncertain transmission and 5xx outcomes stay UNKNOWN. Neither outcome permits another inference on the same job. SUCCEEDED means usage was reconciled, not that a nonempty selection or AI-assisted publication occurred.

Live acceptance completed on 2026-12-02: prompt 3 produced a real four-ID selection and an AI_ORGANIZED version after prompt 2's honest abstention. The old job/reservation was not retried or reset. The next request occurred after normal admission expiry and preserved the earlier day's reservation. Real reload/cache checks caused no new inference. See AI_EVALUATION.md for exact usage and sample limits.

## Week 3 category handling — 2026-12-02

Canonical persisted BOOK/MUSIC determines context collection and evidence policy; no request category override exists. BOOK keeps its exact prior fingerprint/prompt markers, preserving compatible cached reports. MUSIC fingerprints include type MUSIC, recording scope and prompt music1. Same durable jobs, snapshot immutability, quota ledger, recovery and fenced publication serve both categories.

Music core bibliographic facts do not enter inference merely because they are CC0. Eligible CONTEXT must be explicitly ai_eligible and use the reviewed MusicBrainz core or original-curated Music policy. Eligible work writing credits and recording production relationships preserve full scope/qualifiers; sampled release credits remain excluded. At most four deterministic eligible entries, with original curated identity context first, enter the same 3500-byte envelope. Oversized complete values fail before transmission; nothing is truncated to obtain a model result. Music prompts request ID ordering for a recording fact sheet, prohibit mood/audio/lyrics/meaning claims and allow abstention. Java appends all source values and never accepts model-proposed facts.

Music facts-only reports group recording, composition, release and release-group evidence. Missing credits, contextual interpretation, mood and listening suggestions remain unavailable. No audio is analyzed. Both categories share one reservation/minute, one concurrent AI reservation, 20/day and no repeat call on a prior reservation, including UNKNOWN. Reload/cache reuse never starts inference. Live Music verification is capped at three actual requests and is separate from deterministic synthetic evaluation; actual results belong in RELEASE_READINESS.md and AI_EVALUATION.md.
