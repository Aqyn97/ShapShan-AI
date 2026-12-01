# Database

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
