# Week 2 research pipeline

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
