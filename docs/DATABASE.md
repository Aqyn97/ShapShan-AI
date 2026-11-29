# Database

PostgreSQL **17.12**. `V1__book_catalog.sql` is the sole initial schema migration. No H2 or Hibernate DDL mutation. Existing production migrations must never be rewritten after release.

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

JPA reads the content entity; JDBC handles explicit relational/provenance queries and inserts within the same datasource/transaction manager. DTOs cross API boundaries. Evidence and metadata commit together. Original snapshots are reused; no background refresh is claimed. No AI job/report/usage/provider-cache tables exist.
