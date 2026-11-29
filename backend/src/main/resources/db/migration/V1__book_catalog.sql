CREATE TABLE content_items (
 id UUID PRIMARY KEY,
 work_id VARCHAR(40) NOT NULL UNIQUE CHECK (work_id ~ '^OL[0-9]+W$'),
 title VARCHAR(1000) NOT NULL CHECK (length(title) > 0),
 first_publication VARCHAR(200),
 retrieved_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE contributors (
 id UUID PRIMARY KEY,
 author_id VARCHAR(40) NOT NULL UNIQUE CHECK (author_id ~ '^OL[0-9]+A$'),
 name VARCHAR(500),
 retrieved_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE content_contributors (
 content_id UUID NOT NULL REFERENCES content_items(id),
 contributor_id UUID NOT NULL REFERENCES contributors(id),
 position INTEGER NOT NULL CHECK (position >= 0),
 PRIMARY KEY(content_id, contributor_id),
 UNIQUE(content_id, position)
);
CREATE INDEX content_contributors_contributor_idx ON content_contributors(contributor_id);
CREATE TABLE book_editions (
 id UUID PRIMARY KEY,
 content_id UUID NOT NULL REFERENCES content_items(id),
 edition_id VARCHAR(40) NOT NULL UNIQUE CHECK (edition_id ~ '^OL[0-9]+M$'),
 title VARCHAR(1000) NOT NULL CHECK (length(title) > 0),
 publication_date VARCHAR(200),
 languages JSONB NOT NULL DEFAULT '[]' CHECK (jsonb_typeof(languages) = 'array'),
 publishers JSONB NOT NULL DEFAULT '[]' CHECK (jsonb_typeof(publishers) = 'array'),
 retrieved_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX book_editions_content_idx ON book_editions(content_id);
-- An ISBN is a candidate identifier, not a globally unique identity: provider catalogues can contain duplicates.
CREATE TABLE external_identifiers (
 edition_id UUID NOT NULL REFERENCES book_editions(id),
 isbn13 VARCHAR(13) NOT NULL CHECK (isbn13 ~ '^97[89][0-9]{10}$'),
 CHECK ((substring(isbn13,1,1)::integer * 1 + substring(isbn13,2,1)::integer * 3 + substring(isbn13,3,1)::integer * 1 + substring(isbn13,4,1)::integer * 3 + substring(isbn13,5,1)::integer * 1 + substring(isbn13,6,1)::integer * 3 + substring(isbn13,7,1)::integer * 1 + substring(isbn13,8,1)::integer * 3 + substring(isbn13,9,1)::integer * 1 + substring(isbn13,10,1)::integer * 3 + substring(isbn13,11,1)::integer * 1 + substring(isbn13,12,1)::integer * 3 + substring(isbn13,13,1)::integer * 1) % 10 = 0),
 PRIMARY KEY(edition_id, isbn13)
);
CREATE INDEX external_identifiers_isbn_idx ON external_identifiers(isbn13);
CREATE TABLE sources (
 id UUID PRIMARY KEY,
 content_id UUID NOT NULL REFERENCES content_items(id),
 provider VARCHAR(40) NOT NULL CHECK (provider = 'OPEN_LIBRARY'),
 external_id VARCHAR(40) NOT NULL CHECK (external_id ~ '^OL[0-9]+[WMA]$'),
 url VARCHAR(200) NOT NULL CHECK (url = 'https://openlibrary.org/' || CASE right(external_id, 1) WHEN 'W' THEN 'works/' WHEN 'M' THEN 'books/' WHEN 'A' THEN 'authors/' END || external_id),
 retrieved_at TIMESTAMPTZ NOT NULL,
 policy VARCHAR(120) NOT NULL,
 UNIQUE(content_id, external_id)
);
CREATE TABLE evidence_records (
 id UUID PRIMARY KEY,
 source_id UUID NOT NULL REFERENCES sources(id),
 field VARCHAR(100) NOT NULL,
 value JSONB NOT NULL,
 evidence_type VARCHAR(40) NOT NULL CHECK (evidence_type = 'SOURCE_SUPPORTED_METADATA'),
 UNIQUE(source_id, field)
);
CREATE INDEX sources_content_idx ON sources(content_id);
