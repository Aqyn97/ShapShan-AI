# Week 2 evaluation

`evaluation/cases.jsonl` contains 40 distinct synthetic contract cases; normal Maven execution runs them through AiSelectionValidatorTest. Additional tests cover duplicate/non-string IDs, evidence eligibility, HTTP failures, quota concurrency and deterministic AI publication/cache reuse. Test output uses JUnit XML in target/surefire-reports and target/failsafe-reports. Command: `cd backend && ./mvnw verify`.

Cases cover ordinary selection, abstention, sparse evidence, ambiguous identities, edition scopes, unknown/cross-content IDs, unsupported metadata, fabricated quotations, celebrity associations, injection, unsafe strings and schema/type violations. They are synthetic and not human-reviewed factual accuracy judgments. Invalid examples are never published. Local contract validity and reference isolation are measured; semantic source truth, useful literary coverage and independent human review are not inferred from citation presence.

The initial deterministic checkpoint preceded owner free-only confirmation and private credentials. The bounded live follow-up below records actual model observations and usage, with no model-quality score. Optional AI organizes source values rather than creating free-text interpretations. Full release quality evaluation remains Week 4 work.

Observed 2026-12-01: all 40 dataset contract cases passed (eight accepted selections/abstentions; 32 rejected outputs). The broader backend suite passed 96 unit/provider and 31 PostgreSQL integration tests. Human factual accuracy and literary quality remain unmeasured; subsequent provider-reported usage is recorded below. JUnit XML is the machine-readable result format; synthetic fixture token counts are not provider-reported live usage.

## Live observation follow-up — 2026-12-01

Request 1 used the owner's confirmed Free plan and the actual Java enrichment/reservation workflow for OL45804W. Model openai/gpt-oss-20b returned a valid empty evidence-ID selection. Java accepted structured abstention and published FACTS_ONLY report 2a55ac3d-a5f9-4b2a-8f3f-8463581598d2. Provider-reported usage: 1019 input, 237 output, 1256 total tokens. This is a real model observation, not fixture output; it is not an AI-assisted publication or evidence of literary accuracy. The original job was not retried.

The task wording was clarified for attributed fact-sheet organization while keeping eligibility, schema and reference validation unchanged. A new job must satisfy the existing client admission limit and persistent AI ledger; no cooldown, reservation or historical report is reset.

## Completed bounded live acceptance — 2026-12-02

Owner-confirmed Free plan; authenticated model availability passed again on December 2. Two real inference requests were executed through Java and its persistent ledger, within the campaign maximum of five.

| Request | UTC date | Prompt | Validated selection / publication | Input | Output | Total |
| --- | --- | --- | --- | ---: | ---: | ---: |
| 1 | 2026-12-01 | 2 | Empty selection; FACTS_ONLY | 1019 | 237 | 1256 |
| 2 | 2026-12-02 | 3 | Four eligible IDs; AI_ORGANIZED | 1044 | 658 | 1702 |

All token entries are provider-reported values, not estimates. Campaign sums are 2063 input, 895 output and 2958 total. Two SUCCEEDED reservations with input/output usage remain persisted; the provider totals and accepted-selection digests appear in safe audit metadata. No raw prompt, response or reasoning is retained.

Request 2 published report 0329dbdf-8506-4e6f-b112-276935d28c42, version 4, for OL45804W. The selected sequence is original work/edition identity context, P136 genre, P577 publication statement and P31 work classification. The four published prefix IDs reproduce the accepted selection digest, and all 17 values match original persisted evidence. Open Library bibliographic values were excluded from inference and appended by Java.

Implementing-agent relevance review: these selections provide useful catalog context and provenance ordering. They do not establish plot, themes, readership or independent source truth. No human literary accuracy, semantic coverage percentage or comprehensive model reliability is measured by this two-call sample. The 40 synthetic adversarial cases remain a separate deterministic contract evaluation.

Real browser verification passed desktop/mobile axe with zero violations, no horizontal overflow, keyboard traversal to evidence, immutable reload and HTTP 200 cached enrichment. Reservation count stayed two and job count stayed seven. No inference was triggered by page load or reload.

## Week 3 deterministic Music evaluation — 2026-12-02

`evaluation/music-cases.jsonl` adds 40 distinct synthetic contract cases; the original 40 book cases remain unchanged and execute together. Cases cover same-title ambiguity, covers, composition/recording/release scope, missing writer/producer/duration, partial dates, insufficient context, excluded genre/rating/annotation, fabricated mood/lyrics/celebrity/audio/suggestions, foreign and cross-category IDs, duplicate/non-string IDs, injection, malformed structures and valid abstention/ordering.

These 80 cases measure the strict local output/allowlist contract, not human music accuracy. Domain/provider/PostgreSQL tests separately verify identities, roles, provenance, policies, concurrency, rollback and migrations. Live model observations are recorded separately after actual provider usage. Implementing-agent relevance review is not independent human semantic approval; no accuracy percentage or model-quality benchmark is claimed.

Live Music observation: one genuine request on 2026-12-02, prompt music1/model openai/gpt-oss-20b, selected four eligible IDs (two recording producers and two composition composers). Report ce3dbcb2-e2db-4a63-a76c-147cce84e044 published AI_ORGANIZED with all 47 source values unchanged. Usage 962 input + 210 output = 1172 total tokens. Reload and HTTP 200 cached enrichment added no reservation. Three historical Book/Music reservations remain; no reset or same-job retry. The 40 Music contract cases passed (16 accepted including abstentions, 24 rejected); these synthetic counts are separate from the one model observation and do not measure human accuracy.
