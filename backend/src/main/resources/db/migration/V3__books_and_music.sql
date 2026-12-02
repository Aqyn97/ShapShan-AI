ALTER TABLE content_items ADD COLUMN content_type text NOT NULL DEFAULT 'BOOK' CHECK(content_type IN ('BOOK','MUSIC'));
ALTER TABLE content_items ADD COLUMN recording_mbid uuid UNIQUE;
ALTER TABLE content_items ALTER COLUMN work_id DROP NOT NULL;
ALTER TABLE content_items ADD CONSTRAINT content_identity_kind CHECK (
 (content_type='BOOK' AND work_id IS NOT NULL AND recording_mbid IS NULL)
 OR (content_type='MUSIC' AND work_id IS NULL AND recording_mbid IS NOT NULL AND first_publication IS NULL));
ALTER TABLE content_items ADD UNIQUE(id,content_type);
ALTER TABLE content_items ADD UNIQUE(id,recording_mbid);
CREATE FUNCTION content_identity_immutable() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN
 IF (NEW.id,NEW.content_type,NEW.work_id,NEW.recording_mbid) IS DISTINCT FROM (OLD.id,OLD.content_type,OLD.work_id,OLD.recording_mbid)
 THEN RAISE EXCEPTION 'Canonical identity is immutable'; END IF; RETURN NEW; END $$;
CREATE TRIGGER content_identity_immutable BEFORE UPDATE ON content_items FOR EACH ROW EXECUTE FUNCTION content_identity_immutable();
ALTER TABLE book_editions ADD COLUMN content_type text NOT NULL DEFAULT 'BOOK' CHECK(content_type='BOOK');
ALTER TABLE book_editions ADD FOREIGN KEY(content_id,content_type) REFERENCES content_items(id,content_type);
ALTER TABLE content_contributors ADD COLUMN content_type text NOT NULL DEFAULT 'BOOK' CHECK(content_type='BOOK');
ALTER TABLE content_contributors ADD FOREIGN KEY(content_id,content_type) REFERENCES content_items(id,content_type);
ALTER TABLE sources ADD COLUMN content_type text NOT NULL DEFAULT 'BOOK' CHECK(content_type IN ('BOOK','MUSIC'));
ALTER TABLE sources ADD FOREIGN KEY(content_id,content_type) REFERENCES content_items(id,content_type);
ALTER TABLE sources ADD UNIQUE(id,content_id);
ALTER TABLE sources ALTER COLUMN external_id TYPE varchar(120);
ALTER TABLE sources DROP CONSTRAINT sources_content_id_external_id_key;
ALTER TABLE sources ADD UNIQUE(content_id,provider,external_id);
ALTER TABLE sources DROP CONSTRAINT sources_identity_policy;
ALTER TABLE sources ADD CONSTRAINT sources_identity_policy CHECK (
 (content_type='BOOK' AND (
 (provider='OPEN_LIBRARY' AND external_id ~ '^OL[0-9]+[WMA]$' AND url='https://openlibrary.org/' || CASE right(external_id,1) WHEN 'W' THEN 'works/' WHEN 'M' THEN 'books/' WHEN 'A' THEN 'authors/' END || external_id)
 OR (provider='WIKIDATA' AND external_id ~ '^Q[0-9]+$' AND url='https://www.wikidata.org/wiki/' || external_id AND policy='WIKIDATA_CC0_2026_12_01')
 OR (provider='CURATED' AND external_id ~ '^curated-OL[0-9]+W$' AND url='https://openlibrary.org/dev/docs/api/books' AND policy='CURATED_ORIGINAL_2026_12_01')))
 OR (content_type='MUSIC' AND (
 (provider='MUSICBRAINZ' AND external_id ~ '^(recording|work|release|release-group):[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' AND url='https://musicbrainz.org/' || replace(external_id,':','/') AND policy='MUSICBRAINZ_CORE_CC0_2026_12_02')
 OR (provider='CURATED' AND external_id ~ '^curated-recording:[0-9a-f-]{36}$' AND url='https://musicbrainz.org/doc/Recording' AND policy='CURATED_MUSIC_ORIGINAL_2026_12_02'))));
CREATE FUNCTION source_identity_immutable() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN
 IF (NEW.id,NEW.content_id,NEW.content_type,NEW.provider,NEW.external_id) IS DISTINCT FROM (OLD.id,OLD.content_id,OLD.content_type,OLD.provider,OLD.external_id)
 THEN RAISE EXCEPTION 'Source identity is immutable'; END IF; RETURN NEW; END $$;
CREATE TRIGGER source_identity_immutable BEFORE UPDATE ON sources FOR EACH ROW EXECUTE FUNCTION source_identity_immutable();
CREATE TABLE music_recordings (
 content_id uuid PRIMARY KEY, content_type text NOT NULL DEFAULT 'MUSIC' CHECK(content_type='MUSIC'), recording_mbid uuid NOT NULL,
 duration_ms bigint CHECK(duration_ms BETWEEN 0 AND 86400000), disambiguation varchar(1000), coverage jsonb NOT NULL CHECK(jsonb_typeof(coverage)='array'),
 FOREIGN KEY(content_id,content_type) REFERENCES content_items(id,content_type),
 FOREIGN KEY(content_id,recording_mbid) REFERENCES content_items(id,recording_mbid), UNIQUE(content_id,recording_mbid));
CREATE TABLE music_artists (mbid uuid PRIMARY KEY);
CREATE TABLE music_artist_credits (
 content_id uuid NOT NULL REFERENCES music_recordings(content_id), position integer NOT NULL CHECK(position BETWEEN 0 AND 11),
 artist_mbid uuid NOT NULL REFERENCES music_artists(mbid), artist_name varchar(500) NOT NULL, credited_name varchar(500) NOT NULL, join_phrase varchar(100) NOT NULL,
 PRIMARY KEY(content_id,position));
CREATE INDEX music_artist_recordings_idx ON music_artist_credits(artist_mbid,content_id);
CREATE TABLE music_works (
 content_id uuid NOT NULL REFERENCES music_recordings(content_id), work_mbid uuid NOT NULL, title varchar(1000), performance jsonb NOT NULL, PRIMARY KEY(content_id,work_mbid));
CREATE TABLE music_release_groups (mbid uuid PRIMARY KEY);
CREATE TABLE music_releases (
 content_id uuid NOT NULL REFERENCES music_recordings(content_id), release_mbid uuid NOT NULL, title varchar(1000) NOT NULL,
 release_date varchar(10) CHECK(release_date ~ '^[0-9]{4}(-[0-9]{2}(-[0-9]{2})?)?$'),
 release_group_mbid uuid REFERENCES music_release_groups(mbid), release_group_title varchar(1000), primary_type varchar(100),
 PRIMARY KEY(content_id,release_mbid));
CREATE TABLE music_credits (
 content_id uuid NOT NULL REFERENCES music_recordings(content_id), credit_key varchar(64) NOT NULL,
 scope text NOT NULL CHECK(scope IN ('RECORDING','WORK','RELEASE')), entity_mbid uuid NOT NULL,
 recording_ref uuid, work_ref uuid, release_ref uuid,
 artist_mbid uuid NOT NULL REFERENCES music_artists(mbid), role varchar(100) NOT NULL, relationship_type_id uuid NOT NULL,
 source_id uuid NOT NULL, detail jsonb NOT NULL CHECK(jsonb_typeof(detail)='object'),
 PRIMARY KEY(content_id,credit_key), FOREIGN KEY(source_id,content_id) REFERENCES sources(id,content_id),
 FOREIGN KEY(content_id,recording_ref) REFERENCES music_recordings(content_id,recording_mbid),
 FOREIGN KEY(content_id,work_ref) REFERENCES music_works(content_id,work_mbid),
 FOREIGN KEY(content_id,release_ref) REFERENCES music_releases(content_id,release_mbid),
 CHECK ((scope='RECORDING' AND recording_ref=entity_mbid AND work_ref IS NULL AND release_ref IS NULL AND recording_ref IS NOT NULL)
 OR (scope='WORK' AND work_ref=entity_mbid AND recording_ref IS NULL AND release_ref IS NULL AND work_ref IS NOT NULL)
 OR (scope='RELEASE' AND release_ref=entity_mbid AND recording_ref IS NULL AND work_ref IS NULL AND release_ref IS NOT NULL)));
CREATE FUNCTION music_credit_source_check() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN
 IF NOT EXISTS(SELECT 1 FROM sources WHERE id=NEW.source_id AND content_id=NEW.content_id AND provider='MUSICBRAINZ'
 AND external_id=lower(NEW.scope)||':'||NEW.entity_mbid::text) THEN RAISE EXCEPTION 'Incorrect music credit source scope'; END IF; RETURN NEW; END $$;
CREATE TRIGGER music_credit_source_check BEFORE INSERT OR UPDATE ON music_credits FOR EACH ROW EXECUTE FUNCTION music_credit_source_check();

CREATE FUNCTION music_source_scope_check() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN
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
CREATE TRIGGER music_source_scope_check BEFORE INSERT ON sources FOR EACH ROW EXECUTE FUNCTION music_source_scope_check();
