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

## Practical owner review before public release

Use a real human reviewer; record whether this is owner review or an independent external reviewer. No review is completed by publishing this checklist. Keep the reviewer's identity/contact and raw notes in ignored private storage, and publish only an approved factual summary.

Start with the two real facts-only reports in the preserved development database: Fantastic Mr Fox `67ec1597-a22a-4dc6-83ef-41033393d053` and Midnight City `b358e917-4192-4e9b-a281-a0546e63e17d`. If using the local UI, start `./scripts/dev.sh`, open `/reports/REPORT_UUID` at `http://127.0.0.1:5173`, and read/expand sources without clicking an AI submission. Stop the owned supervisor and Compose database afterward; keep the volume. Alternatively, inspect the same public report DTOs in `published-reports.json` without starting services. A fresh hosted database generates different IDs for its two `/demo` facts-only examples.

| Actual example | Exact identity/source to inspect | Questions the reviewer must resolve |
| --- | --- | --- |
| Fantastic Mr Fox | Work OL45804W; Wikidata Q2320903; source links in the facts report | Is Roald Dahl attributed as author? Do classifications match the cited statements? Are work and selected edition dates/scopes distinct? Does the overview avoid inventing a plot? Is the readership suggestion clearly subjective? |
| The Left Hand of Darkness | Preview OL59800W / Q2008211 in the contextual library | Does the P648 statement match this exact work? Do Ursula K. Le Guin and each classification match the source revision? Are classifications kept separate from claims about plot, author intent or reader identity? |
| Frankenstein | Preview OL450063W / Q150827 | Is this Mary Shelley's work rather than an adaptation/edition? Is every displayed contextual assertion actually supported? Do not infer a creation date from a publication date |
| The Lord of the Rings and The Fellowship of the Ring | Separate previews OL27448W / Q15228 and OL15331214W / Q208002 | Are the composite work and its part distinct? Is a documented subject/group distinguished from literary interpretation? Flag confusing classifications even when faithfully attributed |
| Midnight City | Recording e83bc6ba-eff9-412c-8c11-5153672f25e7; linked composition and source relationships | Is the artist credit M83? Are the displayed production contributors supported at recording level? Are writers/composers attributed to their linked composition? Are sampled releases labeled incomplete? Are unsupported genre/mood/audio/listening claims absent? |
| Instant Crush (Lewis Lastella edit) | Preview recording 8e8825c5-8ce3-48de-87b6-76c1a9e2d859 | Is the edit distinguished from another same-title recording? Does the credited artist match the exact source? With no supplied composition link, are songwriting claims withheld? |

For **each** selected report or preview:

- [ ] Record the case ID, exact work/recording and report version or preview status, UTC review date and source revision/retrieval date.
- [ ] Open each actual source link and check identity plus every objective contextual statement; count claims checked and unsupported/contradicted claims. A citation's presence alone is insufficient.
- [ ] Check essential values and edition/recording/composition/release scope against the original evidence. Verify that no quote, lyric, cover or unsupported association was added.
- [ ] Confirm subjective suggestions and missing-information disclosures are understandable. Record clarity/relevance/coverage/usefulness separately on the existing 0–4 rubric.
- [ ] Check the first-screen overview, expand sources, navigate by keyboard and reload. Do not request new inference merely to perform a review.
- [ ] Classify every finding, record the evidence and required correction/withdrawal, and explicitly record pass/fail. Any wrong identity, fabricated source or unsupported objective claim blocks approval for that sample.
- [ ] Review corrections as a new version; do not mark a changed unit under the same frozen version as retrospectively reviewed.

Review all 12 contextual previews and the eight actual snapshot versions if feasible. This yields 20 cases, **not 20 distinct published reports**. Broader representative report coverage remains a target. Owner sign-off must state the actual sample and reviewer role; an independent-human accuracy claim requires independent human review with a defined denominator. None has been recorded yet.
