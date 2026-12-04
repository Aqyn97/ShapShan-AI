# Database

## V4 release operations — 2026-12-04

V1–V3 remain byte-for-byte unchanged. Forward V4 adds `provider_control` (three provider timing/pause rows), immutable `evidence_policies` (version/license/review/attribution/scope/storage/inference/publication), private `report_feedback` (category/time/salted hash/report FK with authoritative unique deduplication) and `demo_reports` (reviewed report FK). Source identity constraints add the exact-ID EDITORIAL policy without relaxing existing Book/Music checks; the source trigger binds editorial identity to its canonical root. Existing reports/snapshots/claims/quota reservations are not updated.

Contextual evidence values retain exact identity statement IDs, source revision when supplied, unit support references, review timestamp/status and library version; external source IDs are versioned. Policy registration is not blanket permission for every field returned by a provider. Original wording remains subject to repository licensing; CC0 describes underlying reviewed structured facts, not an owner license grant.

```mermaid
erDiagram
  content_items ||--o{ sources : exact_identity
  sources ||--o{ evidence_records : attributes
  content_items ||--o{ research_snapshots : freezes
  research_snapshots ||--o{ research_snapshot_evidence : contains
  research_snapshots ||--o{ research_jobs : schedules
  research_jobs ||--o| research_reports : publishes
  research_reports ||--o{ research_claims : orders
  research_snapshot_evidence ||--o{ research_claims : composite_content_FK
  research_jobs ||--o| ai_reservations : reserves_once
  research_reports ||--o{ report_feedback : private_flags
  research_reports ||--o| demo_reports : reviewed_examples
```

Backup, populated migration comparison and restore evidence are in RELEASE_READINESS.md; retention and correction SQL are in OPERATIONS.md. Do not truncate audit tables or edit frozen history to fix source errors.

## Historical Week 1–3 notes

The following sections preserve the earlier milestone design and observations. Current Week 4 contracts above supersede their planned production/pacing statements.

PostgreSQL **17.12**. `V1__book_catalog.sql` is the initial Week 1 schema migration. No H2 or Hibernate DDL mutation. Existing production migrations must never be rewritten after release.

| Table | Purpose / integrity |
| --- | --- |
| content_items | UUID canonical identity, unique exact work ID, required bounded title, nullable work publication date, retrieval time |
| contributors | UUID, unique exact author ID, nullable name, original retrieval time |
| content_contributors | FK work/author relationship, unique pair and position; index for author lookup |
| book_editions | UUID, FK canonical work, unique edition ID, bounded edition facts, JSON arrays, timestamp; work index |
| external_identifiers | edition FK + ISBN-13 composite PK, normalized ISBN prefix/shape/checksum constraint; ISBN candidate lookup index |
| sources | FK content, provider constant, exact source ID, allowlisted URL shape, retrieval time, policy; unique content/external ID |
| evidence_records | source FK, normalized JSONB field value, supported-metadata evidence type; unique source/field |

Provider IDs have database shape checks. ISBNs are unique per edition, not globally: duplicate third-party ISBN records cannot cause automatic work merging. Work identity takes precedence; edition ownership cannot change silently. Translations remain editions of their explicit provider-linked work. Internal IDs and bookkeeping timestamps derive from the application; external factual values and relationships are traceable through source/evidence records.

Write transaction: insert work `ON CONFLICT(work_id) DO NOTHING` → read winning UUID → lock work row → create facts/evidence only for a new snapshot → attach a new edition using its unique ID → check canonical ownership → persist ISBNs and source evidence. Contributor inserts acquire locks in sorted external-ID order while credits retain provider order. Writes have a ten-second transaction timeout. A conflicting edition owner throws and rolls back the entire new-work transaction. External HTTP has already completed before this transaction begins. Concurrent identical selection is tested against a disposable real PostgreSQL container.

JPA reads the content entity; JDBC handles explicit relational/provenance queries and inserts within the same datasource/transaction manager. DTOs cross API boundaries. Evidence and metadata commit together. Original snapshots are reused; no background refresh is claimed. The Week 1 baseline had no AI job/report/usage tables; V2 adds research persistence below. No provider-cache table is needed.

## Week 2 migration V2

V1 remains unchanged. V2 extends existing evidence with storage/AI/publication eligibility and categories; source identity constraints preserve Open Library rules and add exact Wikidata/curated source policies.

New tables: research_control (persistent admission salt and provider pause), research_snapshots, research_snapshot_evidence, research_jobs, research_reports, research_claims, research_current, research_withdrawals and ai_reservations. Composite foreign keys enforce matching report/content/snapshot/evidence identities. A snapshot insertion trigger rejects ineligible or cross-content evidence. Unique request keys deduplicate admission and unique report job IDs prevent duplicate publication; per-content versions are unique. Published report, claim and snapshot UPDATE/DELETE operations are rejected by triggers.

Queue/lease/client-time indexes support acquisition, recovery and hourly admission. Quota timestamps support UTC-day accounting. Publication locks the job and canonical content, inserts the report and claims, updates the current pointer, then rechecks fence/worker/expiry before marking complete; any failure rolls back everything. Historical versions remain readable while a newer version is generated.

Administrative withdrawal is direct operator SQL, never a guest endpoint: insert a reason into research_withdrawals and revoke evidence publication eligibility where necessary. Withdrawn reports return 404; withdrawal count changes future submission identity. Do not delete immutable history. The operator must review evidence before authorizing regeneration.

## Week 3 forward migration V3 — 2026-12-02

V1/V2 are unchanged. V3 adds `content_type` and a unique nullable `recording_mbid` to the existing root, permits null `work_id` only for MUSIC, and checks mutually exclusive provider identities. A trigger prevents category/provider identity mutation. Existing UUIDs remain unchanged. BOOK-only composite foreign keys protect editions and author relationships.

Sources are unique by `(content_id,provider,external_id)` and reference the root category. Typed Music external IDs are `recording:MBID`, `work:MBID`, `release:MBID`, `release-group:MBID`; exact HTTPS URL/policy checks and a linked-entity trigger prevent foreign-source attachment. Existing book source policies remain valid. Source identities cannot move between content records.

New tables: `music_recordings`, `music_artists`, `music_artist_credits`, `music_works`, `music_release_groups`, `music_releases`, `music_credits`. Artists and release groups have distinct provider identities; credited names, release/group titles and relationship qualifiers remain in the selected recording's source snapshot. Credits reference their exact recording/work/release using composite FKs and exclusive scope checks. A trigger checks source identity against the credit's scope. Release-level production is never converted to recording production. Partial dates remain strings, validated as year/year-month/date by Java; no January 1 placeholder is created.

Music selection uses `INSERT ... ON CONFLICT(recording_mbid) DO NOTHING`, then locks the winning canonical row. The complete new metadata/provenance transaction rolls back together. Existing recording snapshots are reused. Artist inserts use sorted UUID order to avoid lock-order deadlocks. Five bounded detail queries avoid contributor N+1 reads. Research tables, immutable-history triggers, end-of-transaction lease check and cross-content composite FKs are unchanged.

Disposable tests exercise fresh, actual V1 and representative V2 upgrades, including byte-equivalent historical report/snapshot/job/claim/reservation rows. See RELEASE_READINESS.md for the separate preserved-development backup and migration evidence.
