package kz.shapshan.catalog;

import kz.shapshan.evidence.SourceRecord;
import kz.shapshan.integrations.Metadata;
import kz.shapshan.shared.ApiFailure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

@Repository
public class CatalogStore {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final ContentRepository contents;

    public CatalogStore(JdbcTemplate jdbc, ObjectMapper json, ContentRepository contents) {
        this.jdbc = jdbc;
        this.json = json;
        this.contents = contents;
    }

    /**
     * No external HTTP calls in this transaction. Unique provider IDs arbitrate concurrent inserts.
     */
    @Transactional(timeout = 10)
    public UUID persist(Metadata m) {
        UUID proposed = UUID.randomUUID();
        int created =
                jdbc.update(
                        "INSERT INTO content_items(id,work_id,title,first_publication,retrieved_at)"
                                + " VALUES (?,?,?,?,?) ON CONFLICT(work_id) DO NOTHING",
                        proposed,
                        m.workId(),
                        m.title(),
                        m.firstPublication(),
                        Timestamp.from(m.retrievedAt()));
        UUID id =
                jdbc.queryForObject(
                        "SELECT id FROM content_items WHERE work_id=?", UUID.class, m.workId());
        // Serialize related edition writes for this canonical work. Existing metadata is an
        // immutable
        // snapshot.
        jdbc.queryForObject("SELECT id FROM content_items WHERE id=? FOR UPDATE", UUID.class, id);
        if (created == 1) {
            Map<String, Object> fields = new LinkedHashMap<>();
            fields.put("workId", m.workId());
            fields.put("title", m.title());
            fields.put("firstPublication", m.firstPublication());
            fields.put("authors", m.authors().stream().map(Metadata.Author::id).toList());
            source(id, m.workId(), "works", m.retrievedAt(), fields);
            // Consistent lock order avoids deadlocks when different works share authors in reverse
            // order.
            for (var a :
                    m.authors().stream()
                            .sorted(Comparator.comparing(Metadata.Author::id))
                            .toList()) {
                jdbc.update(
                        "INSERT INTO contributors(id,author_id,name,retrieved_at) VALUES (?,?,?,?)"
                                + " ON CONFLICT(author_id) DO NOTHING",
                        UUID.randomUUID(),
                        a.id(),
                        a.name(),
                        Timestamp.from(a.retrievedAt()));
            }
            int position = 0;
            for (var a : m.authors()) {
                UUID authorId =
                        jdbc.queryForObject(
                                "SELECT id FROM contributors WHERE author_id=?",
                                UUID.class,
                                a.id());
                // Reuse the contributor's factual snapshot and timestamp, including its evidence.
                var stored =
                        jdbc.queryForMap(
                                "SELECT name,retrieved_at FROM contributors WHERE id=?", authorId);
                Map<String, Object> authorFields = new LinkedHashMap<>();
                authorFields.put("authorId", a.id());
                authorFields.put("name", stored.get("name"));
                source(
                        id,
                        a.id(),
                        "authors",
                        ((Timestamp) stored.get("retrieved_at")).toInstant(),
                        authorFields);
                jdbc.update(
                        "INSERT INTO content_contributors(content_id,contributor_id,position)"
                                + " VALUES (?,?,?)",
                        id,
                        authorId,
                        position++);
            }
        }
        if (m.edition() != null) {
            var e = m.edition();
            UUID editionUuid = UUID.randomUUID();
            int editionCreated =
                    jdbc.update(
                            "INSERT INTO"
                                + " book_editions(id,content_id,edition_id,title,publication_date,languages,publishers,retrieved_at)"
                                + " VALUES (?,?,?,?,?,?::jsonb,?::jsonb,?) ON CONFLICT(edition_id)"
                                + " DO NOTHING",
                            editionUuid,
                            id,
                            e.id(),
                            e.title(),
                            e.publicationDate(),
                            encode(e.languages()),
                            encode(e.publishers()),
                            Timestamp.from(e.retrievedAt()));
            UUID owner =
                    jdbc.queryForObject(
                            "SELECT content_id FROM book_editions WHERE edition_id=?",
                            UUID.class,
                            e.id());
            if (!id.equals(owner))
                throw new ApiFailure(
                        409,
                        "This edition already belongs to another canonical work. Choose a different"
                                + " candidate.");
            if (editionCreated == 1) {
                for (String isbn : e.isbn13())
                    jdbc.update(
                            "INSERT INTO external_identifiers(edition_id,isbn13) VALUES (?,?)",
                            editionUuid,
                            isbn);
                Map<String, Object> fields = new LinkedHashMap<>();
                fields.put("editionId", e.id());
                fields.put("workId", m.workId());
                fields.put("title", e.title());
                fields.put("publicationDate", e.publicationDate());
                fields.put("languages", e.languages());
                fields.put("publishers", e.publishers());
                fields.put("isbn13", e.isbn13());
                source(id, e.id(), "books", e.retrievedAt(), fields);
            }
        }
        return id;
    }

    private void source(
            UUID content,
            String external,
            String kind,
            Instant retrieved,
            Map<String, Object> fields) {
        UUID source = UUID.randomUUID();
        jdbc.update(
                "INSERT INTO sources(id,content_id,provider,external_id,url,retrieved_at,policy)"
                        + " VALUES (?,?,'OPEN_LIBRARY',?,?,?,?)",
                source,
                content,
                external,
                "https://openlibrary.org/" + kind + "/" + external,
                Timestamp.from(retrieved),
                "OL_FACTUAL_METADATA_2026_11_29");
        fields.forEach(
                (field, value) ->
                        jdbc.update(
                                "INSERT INTO"
                                    + " evidence_records(id,source_id,field,value,evidence_type)"
                                    + " VALUES (?,?,?,?::jsonb,'SOURCE_SUPPORTED_METADATA')",
                                UUID.randomUUID(),
                                source,
                                field,
                                encode(value)));
    }

    @Transactional(readOnly = true)
    public BookDetails find(UUID id) {
        ContentItem item =
                contents.findById(id)
                        .orElseThrow(
                                () ->
                                        new ApiFailure(
                                                404,
                                                "Book not found. Select a search result first."));
        return new BookDetails(
                item.id(),
                item.workId(),
                item.title(),
                item.firstPublication(),
                item.retrievedAt(),
                authors(id),
                editions(id));
    }

    private List<BookDetails.Contributor> authors(UUID id) {
        return jdbc.query(
                "SELECT a.author_id,a.name FROM contributors a JOIN content_contributors c ON"
                        + " a.id=c.contributor_id WHERE c.content_id=? ORDER BY c.position",
                (rs, n) -> new BookDetails.Contributor(rs.getString(1), rs.getString(2)),
                id);
    }

    private List<BookDetails.Edition> editions(UUID id) {
        return jdbc.query(
                "SELECT * FROM book_editions WHERE content_id=? ORDER BY edition_id",
                (rs, n) ->
                        new BookDetails.Edition(
                                rs.getString("edition_id"),
                                rs.getString("title"),
                                rs.getString("publication_date"),
                                decodeList(rs.getString("languages")),
                                decodeList(rs.getString("publishers")),
                                jdbc.queryForList(
                                        "SELECT isbn13 FROM external_identifiers WHERE edition_id=?"
                                                + " ORDER BY isbn13",
                                        String.class,
                                        rs.getObject("id", UUID.class)),
                                rs.getTimestamp("retrieved_at").toInstant()),
                id);
    }

    @Transactional(readOnly = true)
    public List<SourceRecord> sources(UUID id) {
        if (!Boolean.TRUE.equals(
                jdbc.queryForObject(
                        "SELECT EXISTS(SELECT 1 FROM content_items WHERE id=?)",
                        Boolean.class,
                        id))) throw new ApiFailure(404, "Book not found.");
        return jdbc.query(
                "SELECT * FROM sources WHERE content_id=? ORDER BY external_id",
                (rs, n) -> {
                    UUID sourceId = rs.getObject("id", UUID.class);
                    var evidence =
                            jdbc.query(
                                    "SELECT field,value,evidence_type FROM evidence_records WHERE"
                                            + " source_id=? ORDER BY field",
                                    (e, i) ->
                                            new SourceRecord.Evidence(
                                                    e.getString(1),
                                                    decode(e.getString(2)),
                                                    e.getString(3)),
                                    sourceId);
                    return new SourceRecord(
                            sourceId,
                            rs.getString("provider"),
                            rs.getString("external_id"),
                            rs.getString("url"),
                            rs.getTimestamp("retrieved_at").toInstant(),
                            rs.getString("policy"),
                            evidence);
                },
                id);
    }

    private String encode(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Cannot encode metadata", ex);
        }
    }

    private Object decode(String value) {
        try {
            return json.readValue(value, Object.class);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Invalid stored evidence", ex);
        }
    }

    private List<String> decodeList(String value) {
        try {
            return json.readValue(value, new TypeReference<List<String>>() {});
        } catch (JacksonException ex) {
            throw new IllegalStateException("Invalid stored metadata", ex);
        }
    }
}
