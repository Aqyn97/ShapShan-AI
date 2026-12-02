# Data providers

Policy and API documentation checked **2026-11-29**. Live observations are recorded separately in RELEASE_READINESS.md.

## Open Library

Official references: [API guidelines](https://openlibrary.org/developers/api), [Search API](https://openlibrary.org/dev/docs/api/search), [Works, Editions and ISBN](https://openlibrary.org/dev/docs/api/books), [Licensing](https://openlibrary.org/developers/licensing).

Search returns work candidates with optional author names, first year and edition counts. The adapter requests specific fields and uses `title`, `author`, one-based `page` and `limit`; title and author can be combined. Work keys use `/works/OL…W`, editions `/books/OL…M`, authors `/authors/OL…A`. ISBN lookup identifies an edition and can redirect; the client allows one same-origin edition redirect. An edition's work references are explicit selectable candidates; missing references produce unavailable metadata rather than a guessed work. Search indexes and records can be incomplete or disagree. The ISBN endpoint does not enumerate every duplicate catalogue ISBN record.

Guidelines prioritize human lookup, recommend caching, discourage bulk/high-traffic backend use, and request application identification including contact information. Default traffic is limited to 1 request/second; identified requests have a higher allowance. ShapShan conservatively retains 1 request/second across the instance, with at most four admitted HTTP callers, bounded wait, no automatic retries and global `Retry-After` backoff. Configure `OPEN_LIBRARY_USER_AGENT='ShapShanAI/0.1 (your-real-contact-email)'` for live operation. Outbound requests fail closed with 503 until an operator contact is configured; example and noreply addresses are rejected. Application registration is an owner/operator action before regular public use; it was not submitted during this local implementation.

Timeout: five seconds per HTTP request. Response limit: 1 MiB; JSON depth 30, string length 100,000. At most 12 authors are resolved. Oversized/invalid responses fail explicitly. Rate control and caches are process-local. Retry-After accepts seconds and HTTP dates; valid provider pauses are preserved without a shorter application cap; timestamp arithmetic saturates safely for extreme values. Local input error = 400, empty/not-found ISBN lookup = empty candidates, upstream unusable/timeout = 502, rate/pause = 503 with Retry-After.

## Retention and rights

The Internet Archive asserts no new proprietary rights over the database, while warning that existing rights may apply. Only narrow structured bibliographic facts and attribution are reused. No descriptions, images, full text, song lyrics or raw provider payloads are persisted. This is a conservative scope decision, not a guarantee that all third-party contributions are legally clear. Attribution and source links are shown. Policy ID `OL_FACTUAL_METADATA_2026_11_29` identifies this review. Reassess rights and policy before public launch or expanded reuse.

Canonical snapshots persist locally until an explicit operator database removal; no automated retention deadline is claimed. No commercial bulk ingestion is implemented.

## Cache contract

| Operation | Key | TTL / cap | Invalidation |
| --- | --- | --- | --- |
| Search | mode, NFC/trim/collapsed whitespace query, optional author, page, size; equivalent ISBN-10/13 share ISBN-13 | 10 minutes / 1,000 entries | Expiry or restart |
| Resolution | exact work ID + optional exact edition ID | 1 hour / 500 entries | Expiry or restart |

Case is preserved. Search size defaults to 20, maximum 40; page is 1–100; each query/author is at most 200 characters. Cache entries include only normalized eligible DTOs, never transient errors. Caffeine atomic loads prevent duplicate concurrent loads for one key. Empty search results are successful cacheable responses. A cache hit can serve during an outage; uncached operations return an understandable failure. Already persisted details and sources require no provider access. Resolution still needs provider metadata on a cache miss, even for an existing work.

MusicBrainz is not integrated. The optional Week 2 Groq integration is described below.

## Live compatibility observation — 2026-11-29

The normal Java stack successfully searched title, author, combined title/author and ISBN. A real ISBN result linked edition `OL7353617M` to work `OL45804W`; selection resolved author `OL34184A` and persisted facts plus provenance. Narrow upstream field/type inspection confirmed the fixture assumptions: search `numFound` integer and `docs` array; work `authors` array; edition `works`, ISBNs, languages and publishers arrays; author key/name strings. Work `first_publish_date` was absent, and work/edition titles differed in punctuation. These are supported missing/distinct values, not metadata to invent or merge. No raw provider payloads or descriptions were retained. See RELEASE_READINESS.md for exact observations and limits; this small smoke is not a provider uptime or load guarantee.

## Week 2 evidence policies — 2026-12-01

Open Library bibliographic facts remain publication/storage eligible but excluded from AI. Original project-authored identity explanations are stored in research/curated-context.json, tagged CURATED_ORIGINAL_2026_12_01 and CONTEXT. They explain Work/Edition identity, not plot, literary meaning or readership. Review was by the implementing agent, not an independent human. Genuine source: https://openlibrary.org/dev/docs/api/books . No copied description or book text is included.

Wikidata structured data is CC0; linked documents retain their own rights. See https://www.wikidata.org/wiki/Wikidata:Licensing and https://www.wikidata.org/wiki/Wikidata:Data_access . Optional retrieval uses a controlled P648 external-ID search, requires one matching entity and confirms its exact work ID again in the entity record. No title matching or arbitrary SPARQL. Allowlisted statements P31/P136/P921/P364/P577/P166 retain qualifiers/references and are labeled classifications, not independently verified truth. Deprecations are omitted; missing/ambiguous/unavailable matches skip enrichment. Fixed HTTPS hosts, disabled redirects, a descriptive public-profile User-Agent, one-second pacing, 512 KiB body limit and five-second request timeout apply. No linked reference pages are fetched.

Groq references reviewed: [models](https://console.groq.com/docs/models), [rate limits](https://console.groq.com/docs/rate-limits), [structured outputs](https://console.groq.com/docs/structured-outputs), [billing](https://console.groq.com/docs/billing-faqs), [data](https://console.groq.com/docs/your-data) and [terms](https://console.groq.com/docs/legal/services-agreement). Model availability and account limits must be checked for the owner's organization; multiple keys do not create extra organization quota. Selected model supports strict structured outputs. Free-only account status is an external prerequisite, not established by application quotas. Groq may retain inference data for abuse/reliability purposes for up to 30 days; organization ZDR controls are separate. No account upgrade, payment method or billing setting was changed. Subsequent live use was explicitly authorized by the owner.

Live observation on 2026-12-01: exact work OL45804W matched Wikidata Q2320903; P31, P136 and P577 were stored with qualifiers/references. The existing 13 bibliographic values plus one original identity explanation and three classification fields produced a 17-claim facts-only report. Repeated report requests reused its ID. This small exact-ID observation does not establish catalog-wide match accuracy. Bibliographic retrieval timestamps remain the original November 29 snapshot dates.

## Final account and evidence preflight — 2026-12-01

Owner-confirmed Free plan; the privately configured key's authenticated model list includes active openai/gpt-oss-20b. No account/billing setting was changed. Official model and strict structured-output documentation was rechecked; organization-specific limits remain authoritative. Open Library inference exclusion and existing source policies are unchanged.

Three actual canonical works have eligible context: Fantastic Mr Fox OL45804W ↔ Wikidata Q2320903 (four contextual/classification fields); The Left Hand of Darkness OL59800W ↔ Q2008211 (four fields); 1984 OL1168083W ↔ Q208460 (five fields). Exact P648 identities were checked; no title-based merge was used. Pride and Prejudice OL66554W received no exact enrichment and was skipped for AI evidence rather than assigned a guessed match. Curated work/edition explanations remain original agent-reviewed wording, not human literary evaluation.

Live acceptance on 2026-12-02: authenticated model availability was rechecked and the second controlled inference selected four eligible records. The campaign used two requests total (one abstention, one AI-organized report), with provider-reported totals 1256 and 1702 tokens. Owner-confirmed Free status is not represented as an independent billing audit. No upgrade, billing change, paid fallback or permission expansion occurred. The exact-source policy and metadata/artwork restrictions remain unchanged.
