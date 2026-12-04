package kz.shapshan.research;

import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.*;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

/**
 * Reviewed, exact-ID contextual units; this is not a discovery database or model-generated prose.
 */
@Service
public class ContextLibrary {
    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final Map<String, JsonNode> entries;

    public ContextLibrary(JdbcTemplate db, ObjectMapper json) throws java.io.IOException {
        this.db = db;
        this.json = json;
        try (var in = new ClassPathResource("research/context-library.json").getInputStream()) {
            entries = validate(json.readTree(in.readAllBytes()));
        }
    }

    static Map<String, JsonNode> validate(JsonNode root) {
        if (!root.isArray() || root.size() > 30)
            throw new IllegalArgumentException("Invalid context library");
        var result = new LinkedHashMap<String, JsonNode>();
        for (var entry : root) {
            String type = entry.path("contentType").asString(),
                    id = entry.path("canonicalId").asString(),
                    url = entry.path("sourceUrl").asString();
            if (!(type.equals("BOOK")
                            && id.matches("OL[0-9]{1,15}W")
                            && url.matches("https://www[.]wikidata[.]org/wiki/Q[0-9]{1,15}"))
                    && !(type.equals("MUSIC")
                            && id.matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")
                            && url.equals("https://musicbrainz.org/recording/" + id)))
                throw new IllegalArgumentException("Invalid contextual source identity");
            if (!entry.path("policy").asString().equals("EDITORIAL_CC0_ORIGINAL_2026_12_03")
                    || entry.path("version").asInt() != 1
                    || entry.path("identityStatements").isEmpty())
                throw new IllegalArgumentException("Unreviewed context policy");
            Instant.parse(entry.path("retrievedAt").asString());
            Instant.parse(entry.path("reviewedAt").asString());
            if (!entry.path("units").isArray() || entry.path("units").size() > 4)
                throw new IllegalArgumentException();
            var fields = new HashSet<String>();
            for (var unit : entry.path("units")) {
                if (!unit.path("field").asString().matches("editorial[.][a-z]{1,30}")
                        || !fields.add(unit.path("field").asString())
                        || unit.path("text").asString().isBlank()
                        || unit.path("text").asString().length() > 1200
                        || !Set.of(
                                        "QUICK_UNDERSTANDING",
                                        "DOCUMENTED_CONTEXT",
                                        "IDEAS",
                                        "SUITABILITY")
                                .contains(unit.path("section").asString())
                        || !Set.of("DOCUMENTED_CONTEXT", "EDITORIAL_SUGGESTION")
                                .contains(unit.path("kind").asString())
                        || !unit.path("support").isArray()
                        || unit.path("support").isEmpty()
                        || unit.path("review").asString().isBlank())
                    throw new IllegalArgumentException("Unsupported contextual unit");
            }
            if (result.put(type + ":" + id, entry) != null)
                throw new IllegalArgumentException("Duplicate contextual identity");
        }
        return Collections.unmodifiableMap(result);
    }

    @Transactional(timeout = 5)
    public void enrich(UUID content) {
        var rows =
                db.queryForList(
                        "SELECT content_type,coalesce(work_id,recording_mbid::text) identity FROM"
                                + " content_items WHERE id=?",
                        content);
        if (rows.isEmpty()) throw new kz.shapshan.shared.ApiFailure(404, "Content not found.");
        var row = rows.getFirst();
        var entry = entries.get(row.get("content_type") + ":" + row.get("identity"));
        if (entry == null) return;
        UUID source = UUID.randomUUID();
        int inserted =
                db.update(
                        "INSERT INTO"
                            + " sources(id,content_id,content_type,provider,external_id,url,retrieved_at,policy)"
                            + " VALUES (?,?,?,'EDITORIAL',?,?,?,?) ON"
                            + " CONFLICT(content_id,provider,external_id) DO NOTHING",
                        source,
                        content,
                        row.get("content_type"),
                        "editorial:" + row.get("identity") + ":v1",
                        entry.path("sourceUrl").asString(),
                        Timestamp.from(Instant.parse(entry.path("retrievedAt").asString())),
                        entry.path("policy").asString());
        if (inserted == 1)
            for (var unit : entry.path("units")) {
                var value = unit.deepCopy();
                var object = (tools.jackson.databind.node.ObjectNode) value;
                for (String field :
                        List.of("identityStatements", "sourceRevision", "reviewedAt", "version"))
                    object.set(field, entry.path(field));
                db.update(
                        "INSERT INTO"
                            + " evidence_records(id,source_id,field,value,evidence_type,storage_eligible,ai_eligible,publication_eligible,category)"
                            + " VALUES"
                            + " (?,?,?,?::jsonb,'SOURCE_SUPPORTED_METADATA',true,true,true,'CONTEXT')",
                        UUID.randomUUID(),
                        source,
                        unit.path("field").asString(),
                        json.writeValueAsString(value));
            }
    }
}
