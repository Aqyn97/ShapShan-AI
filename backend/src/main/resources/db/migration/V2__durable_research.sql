ALTER TABLE evidence_records ADD COLUMN storage_eligible boolean NOT NULL DEFAULT true;
ALTER TABLE evidence_records ADD COLUMN ai_eligible boolean NOT NULL DEFAULT false;
ALTER TABLE evidence_records ADD COLUMN publication_eligible boolean NOT NULL DEFAULT true;
CREATE TABLE research_control (id integer PRIMARY KEY CHECK(id=1), client_salt uuid NOT NULL, ai_pause_until timestamptz);
INSERT INTO research_control VALUES (1,gen_random_uuid(),NULL);
CREATE TABLE research_snapshots (
 id uuid PRIMARY KEY, content_id uuid NOT NULL REFERENCES content_items(id), fingerprint varchar(64) NOT NULL,
 created_at timestamptz NOT NULL, UNIQUE(content_id,fingerprint), UNIQUE(id,content_id)
);
CREATE TABLE research_snapshot_evidence (
 snapshot_id uuid NOT NULL, content_id uuid NOT NULL, evidence_id uuid NOT NULL REFERENCES evidence_records(id),
 source_url text NOT NULL CHECK(source_url LIKE 'https://%'), field text NOT NULL, value jsonb NOT NULL,
 policy text NOT NULL, retrieved_at timestamptz NOT NULL, category text NOT NULL,
 ai_eligible boolean NOT NULL, publication_eligible boolean NOT NULL CHECK(publication_eligible),
 PRIMARY KEY(snapshot_id,evidence_id), UNIQUE(snapshot_id,content_id,evidence_id),
 FOREIGN KEY(snapshot_id,content_id) REFERENCES research_snapshots(id,content_id)
);
CREATE FUNCTION research_evidence_content_check() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF NOT EXISTS (SELECT 1 FROM evidence_records e JOIN sources s ON s.id=e.source_id
 WHERE e.id=NEW.evidence_id AND s.content_id=NEW.content_id AND e.storage_eligible AND e.publication_eligible)
 THEN RAISE EXCEPTION 'Ineligible or cross-content evidence'; END IF;
 RETURN NEW;
END $$;
CREATE TRIGGER research_snapshot_content BEFORE INSERT ON research_snapshot_evidence FOR EACH ROW EXECUTE FUNCTION research_evidence_content_check();
CREATE TABLE research_jobs (
 id uuid PRIMARY KEY, content_id uuid NOT NULL REFERENCES content_items(id), snapshot_id uuid NOT NULL,
 request_key text NOT NULL UNIQUE, mode text NOT NULL CHECK(mode IN ('FACTS_ONLY','ENRICH')),
 state text NOT NULL CHECK(state IN ('QUEUED','FETCHING','GENERATING','VALIDATING','COMPLETED','FAILED')),
 created_at timestamptz NOT NULL, updated_at timestamptz NOT NULL, next_attempt_at timestamptz NOT NULL,
 worker_id uuid, lease_until timestamptz, fence bigint NOT NULL DEFAULT 0 CHECK(fence>=0), attempts integer NOT NULL DEFAULT 0 CHECK(attempts BETWEEN 0 AND 3),
 failure text, client_hash varchar(64) NOT NULL,
 FOREIGN KEY(snapshot_id,content_id) REFERENCES research_snapshots(id,content_id),
 CHECK ((state IN ('FETCHING','GENERATING','VALIDATING')) = (worker_id IS NOT NULL AND lease_until IS NOT NULL)),
 UNIQUE(id,content_id)
);
CREATE INDEX research_acquire_idx ON research_jobs(next_attempt_at,created_at) WHERE state='QUEUED';
CREATE INDEX research_leases_idx ON research_jobs(lease_until) WHERE state IN ('FETCHING','GENERATING','VALIDATING');
CREATE INDEX research_client_idx ON research_jobs(client_hash,created_at);
CREATE TABLE research_reports (
 id uuid PRIMARY KEY, content_id uuid NOT NULL REFERENCES content_items(id), snapshot_id uuid NOT NULL,
 job_id uuid NOT NULL UNIQUE, version integer NOT NULL CHECK(version>0), generation_mode text NOT NULL CHECK(generation_mode IN ('FACTS_ONLY','AI_ORGANIZED')),
 schema_version text NOT NULL, prompt_version text NOT NULL, validation_version text NOT NULL,
 model text, created_at timestamptz NOT NULL, limitation text NOT NULL,
 UNIQUE(content_id,version), UNIQUE(id,content_id), UNIQUE(id,content_id,snapshot_id),
 FOREIGN KEY(snapshot_id,content_id) REFERENCES research_snapshots(id,content_id),
 FOREIGN KEY(job_id,content_id) REFERENCES research_jobs(id,content_id)
);
CREATE TABLE research_claims (
 report_id uuid NOT NULL, content_id uuid NOT NULL, snapshot_id uuid NOT NULL,
 position integer NOT NULL CHECK(position BETWEEN 0 AND 99), evidence_id uuid NOT NULL,
 PRIMARY KEY(report_id,position), UNIQUE(report_id,evidence_id),
 FOREIGN KEY(report_id,content_id,snapshot_id) REFERENCES research_reports(id,content_id,snapshot_id),
 FOREIGN KEY(snapshot_id,content_id,evidence_id) REFERENCES research_snapshot_evidence(snapshot_id,content_id,evidence_id)
);
CREATE TABLE research_current (content_id uuid PRIMARY KEY REFERENCES content_items(id),report_id uuid NOT NULL,
 FOREIGN KEY(report_id,content_id) REFERENCES research_reports(id,content_id));
CREATE TABLE research_withdrawals (report_id uuid PRIMARY KEY REFERENCES research_reports(id), reason text NOT NULL, created_at timestamptz NOT NULL);
CREATE TABLE ai_reservations (
 job_id uuid PRIMARY KEY REFERENCES research_jobs(id), reserved_at timestamptz NOT NULL,
 outcome text NOT NULL CHECK(outcome IN ('RESERVED','SUCCEEDED','REJECTED','UNKNOWN')),
 input_estimate integer NOT NULL CHECK(input_estimate BETWEEN 0 AND 4000),
 input_tokens integer CHECK(input_tokens>=0), output_tokens integer CHECK(output_tokens>=0)
);
CREATE INDEX ai_reservation_time_idx ON ai_reservations(reserved_at);
CREATE FUNCTION research_immutable() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN RAISE EXCEPTION 'Immutable research record'; END $$;
CREATE TRIGGER immutable_reports BEFORE UPDATE OR DELETE ON research_reports FOR EACH ROW EXECUTE FUNCTION research_immutable();
CREATE TRIGGER immutable_claims BEFORE UPDATE OR DELETE ON research_claims FOR EACH ROW EXECUTE FUNCTION research_immutable();
CREATE TRIGGER immutable_snapshots BEFORE UPDATE OR DELETE ON research_snapshots FOR EACH ROW EXECUTE FUNCTION research_immutable();
CREATE TRIGGER immutable_snapshot_evidence BEFORE UPDATE OR DELETE ON research_snapshot_evidence FOR EACH ROW EXECUTE FUNCTION research_immutable();
ALTER TABLE evidence_records ADD COLUMN category text NOT NULL DEFAULT 'BIBLIOGRAPHIC' CHECK(category IN ('BIBLIOGRAPHIC','CONTEXT','CLASSIFICATION'));
ALTER TABLE sources DROP CONSTRAINT sources_provider_check;
ALTER TABLE sources DROP CONSTRAINT sources_external_id_check;
ALTER TABLE sources DROP CONSTRAINT sources_check;
ALTER TABLE sources ADD CONSTRAINT sources_identity_policy CHECK (
 (provider='OPEN_LIBRARY' AND external_id ~ '^OL[0-9]+[WMA]$' AND url='https://openlibrary.org/' || CASE right(external_id,1) WHEN 'W' THEN 'works/' WHEN 'M' THEN 'books/' WHEN 'A' THEN 'authors/' END || external_id)
 OR (provider='WIKIDATA' AND external_id ~ '^Q[0-9]+$' AND url='https://www.wikidata.org/wiki/' || external_id AND policy='WIKIDATA_CC0_2026_12_01')
 OR (provider='CURATED' AND external_id ~ '^curated-OL[0-9]+W$' AND url='https://openlibrary.org/dev/docs/api/books' AND policy='CURATED_ORIGINAL_2026_12_01')
);
