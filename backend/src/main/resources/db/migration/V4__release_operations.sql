-- Forward-only. Existing facts, identities, fingerprints, reports and quotas are unchanged.
CREATE TABLE provider_control (
 provider text PRIMARY KEY CHECK(provider IN ('OPEN_LIBRARY','MUSICBRAINZ','WIKIDATA')),
 next_allowed_at timestamptz NOT NULL DEFAULT '-infinity',
 paused_until timestamptz NOT NULL DEFAULT '-infinity'
);
INSERT INTO provider_control(provider) VALUES ('OPEN_LIBRARY'),('MUSICBRAINZ'),('WIKIDATA');
CREATE TABLE evidence_policies (
 id text PRIMARY KEY, version text NOT NULL, license text NOT NULL,
 review_status text NOT NULL CHECK(review_status IN ('AGENT_REVIEWED','OPERATOR_REVIEWED')),
 reviewed_at timestamptz NOT NULL, attribution text NOT NULL,
 storage_permitted boolean NOT NULL, inference_permitted boolean NOT NULL, publication_permitted boolean NOT NULL,
 scope text NOT NULL
);
INSERT INTO evidence_policies VALUES
 ('OL_FACTUAL_METADATA_2026_11_29','1','Narrow bibliographic facts; provider rights caveat','AGENT_REVIEWED','2026-11-29','Open Library; exact source record',true,false,true,'BOOK bibliography'),
 ('WIKIDATA_CC0_2026_12_01','1','CC0 structured data','AGENT_REVIEWED','2026-12-01','Wikidata entity and statement qualifiers',true,true,true,'Exact-ID BOOK context'),
 ('CURATED_ORIGINAL_2026_12_01','1','Original project wording','AGENT_REVIEWED','2026-12-01','Project-authored; official identity documentation',true,true,true,'BOOK identity explanation'),
 ('MUSICBRAINZ_CORE_CC0_2026_12_02','1','CC0 core data only','AGENT_REVIEWED','2026-12-02','MusicBrainz; exact entity and relationship scope',true,true,true,'MUSIC core; explicitly eligible contextual credits only'),
 ('CURATED_MUSIC_ORIGINAL_2026_12_02','1','Original project wording','AGENT_REVIEWED','2026-12-02','Project-authored; official recording documentation',true,true,true,'MUSIC identity explanation'),
 ('EDITORIAL_CC0_ORIGINAL_2026_12_03','1','CC0 structured facts and original project-authored templates','AGENT_REVIEWED','2026-12-03','Named source, exact identity, source statements; editorial suggestions labeled',true,true,true,'Reviewed contextual units; category and exact identity required');
CREATE TABLE report_feedback (
 id uuid PRIMARY KEY, report_id uuid NOT NULL REFERENCES research_reports(id),
 category text NOT NULL CHECK(category IN ('INCORRECT_INFORMATION','WRONG_IDENTITY','MISSING_INFORMATION','CONFUSING_EXPLANATION','BROKEN_SOURCE')),
 received_at timestamptz NOT NULL DEFAULT clock_timestamp(), client_hash varchar(64) NOT NULL,
 UNIQUE(report_id,category,client_hash)
);
CREATE INDEX feedback_received_idx ON report_feedback(received_at);
CREATE INDEX feedback_client_time_idx ON report_feedback(client_hash,received_at);

CREATE TRIGGER immutable_policy BEFORE UPDATE OR DELETE ON evidence_policies FOR EACH ROW EXECUTE FUNCTION research_immutable();
ALTER TABLE sources DROP CONSTRAINT sources_identity_policy;
ALTER TABLE sources ADD CONSTRAINT sources_identity_policy CHECK ((
 (content_type='BOOK' AND (
 (provider='OPEN_LIBRARY' AND external_id ~ '^OL[0-9]+[WMA]$' AND url='https://openlibrary.org/' || CASE right(external_id,1) WHEN 'W' THEN 'works/' WHEN 'M' THEN 'books/' WHEN 'A' THEN 'authors/' END || external_id)
 OR (provider='WIKIDATA' AND external_id ~ '^Q[0-9]+$' AND url='https://www.wikidata.org/wiki/' || external_id AND policy='WIKIDATA_CC0_2026_12_01')
 OR (provider='CURATED' AND external_id ~ '^curated-OL[0-9]+W$' AND url='https://openlibrary.org/dev/docs/api/books' AND policy='CURATED_ORIGINAL_2026_12_01')))
 OR (content_type='MUSIC' AND (
 (provider='MUSICBRAINZ' AND external_id ~ '^(recording|work|release|release-group):[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' AND url='https://musicbrainz.org/' || replace(external_id,':','/') AND policy='MUSICBRAINZ_CORE_CC0_2026_12_02')
 OR (provider='CURATED' AND external_id ~ '^curated-recording:[0-9a-f-]{36}$' AND url='https://musicbrainz.org/doc/Recording' AND policy='CURATED_MUSIC_ORIGINAL_2026_12_02')))) OR
 (provider='EDITORIAL' AND policy='EDITORIAL_CC0_ORIGINAL_2026_12_03' AND (
 (content_type='BOOK' AND external_id ~ '^editorial:OL[0-9]+W:v1$' AND url ~ '^https://www[.]wikidata[.]org/wiki/Q[0-9]+$') OR
 (content_type='MUSIC' AND external_id ~ '^editorial:[0-9a-f-]{36}:v1$' AND url='https://musicbrainz.org/recording/'||split_part(external_id,':',2)))));
CREATE OR REPLACE FUNCTION music_source_scope_check() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN
 IF NEW.provider='EDITORIAL' THEN
  IF NOT EXISTS(SELECT 1 FROM content_items c WHERE c.id=NEW.content_id AND NEW.external_id='editorial:'||coalesce(c.work_id,c.recording_mbid::text)||':v1') THEN RAISE EXCEPTION 'Incorrect editorial identity'; END IF;
  RETURN NEW;
 END IF;
 IF NEW.content_type='MUSIC' THEN
  IF NEW.provider='CURATED' THEN
   IF NOT EXISTS(SELECT 1 FROM content_items WHERE id=NEW.content_id AND NEW.external_id='curated-recording:'||recording_mbid::text) THEN RAISE EXCEPTION 'Incorrect curated recording scope'; END IF;
  ELSIF NOT (
   (split_part(NEW.external_id,':',1)='recording' AND EXISTS(SELECT 1 FROM music_recordings WHERE content_id=NEW.content_id AND recording_mbid::text=split_part(NEW.external_id,':',2))) OR
   (split_part(NEW.external_id,':',1)='work' AND EXISTS(SELECT 1 FROM music_works WHERE content_id=NEW.content_id AND work_mbid::text=split_part(NEW.external_id,':',2))) OR
   (split_part(NEW.external_id,':',1)='release' AND EXISTS(SELECT 1 FROM music_releases WHERE content_id=NEW.content_id AND release_mbid::text=split_part(NEW.external_id,':',2))) OR
   (split_part(NEW.external_id,':',1)='release-group' AND EXISTS(SELECT 1 FROM music_releases WHERE content_id=NEW.content_id AND release_group_mbid::text=split_part(NEW.external_id,':',2)))
  ) THEN RAISE EXCEPTION 'Music source is not linked to this recording'; END IF;
 END IF; RETURN NEW; END $$;

CREATE TABLE demo_reports (report_id uuid PRIMARY KEY REFERENCES research_reports(id),manifest_version integer NOT NULL CHECK(manifest_version=1));
