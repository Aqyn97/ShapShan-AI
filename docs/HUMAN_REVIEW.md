# Human semantic review — pending

Prepared 2026-12-04. **No independent human reviews have been completed; no factual accuracy percentage or usefulness score is claimed.** Automated contract checks and implementing-agent source inspection are separate evidence.

`evaluation/human-review/manifest.json` contains **20 review cases**: 12 source-grounded context previews (10 Book works/2 recordings) and eight genuine published snapshot versions from two explicitly reviewed public identities, Fantastic Mr Fox and Midnight City. `published-reports.json` contains only public report DTO fields and source evidence: no jobs, quota history, client hashes, credentials, raw prompts or full development export. Historical versions intentionally support before/after comparison and are not counted as distinct works.

The target of 20 representative published reports has **not** been met. Twelve previews are not published reports; eight versions do not establish eight distinct items. Broader permitted Music coverage and a more varied published sample remain release-quality work. This manifest makes the current review feasible without fabricating data or model calls.

For context previews, open the exact entry in `backend/src/main/resources/research/context-library.json`; follow identity statement IDs, source revision, scoped support and review date. For actual snapshots, inspect the preserved report values/source links in the JSON file, or open the corresponding report in the preserved local database. New clean production databases contain only the two reviewed demo snapshots, with independently generated report UUIDs reachable through `/demo`; historical URLs are not promised in a new database.

## Rubric and recording

For each case record reviewer identity privately, review date, case ID, source revision/date, exact identity outcome, each objective claim's source support, interpretation labeling, relevance, clarity and useful coverage (0–4), unsupported statements, contradiction/abstention observations, severity and required correction. Keep human names/contact outside the repository unless explicitly approved. Separate each factual check from an opinion/usefulness rating; preserve the denominator and failures.

Release sample gates: zero critical identity errors, fabricated URLs, unsafe cross-content references, unauthorized quotations/lyrics or unsupported objective claims found in the reviewed sample; every factual claim has eligible scoped evidence; interpretive suggestions are labeled; missing evidence is acknowledged. Any violation requires correction/withdrawal and a new review. A proposed 95% factual accuracy threshold requires a defined independently reviewed claim denominator; it is not currently measured or achieved. Score substantive coverage separately so sparse abstention cannot masquerade as complete usefulness.

Review categories: canonical identity; attribution; unchanged factual values; eligibility; semantic support; relevance; abstention; contradictions; prompt injection; category isolation; missing information; usefulness. Compare work versus edition and recording versus composition/release scopes explicitly. Artist credits alone do not establish songwriting; bibliographic metadata does not establish plot. Source attribution alone does not prove source truth.

An owner or other independent knowledgeable reviewer must perform and record this review before claiming human approval. Do not convert agent labels or a passing synthetic test into a completed human review.
