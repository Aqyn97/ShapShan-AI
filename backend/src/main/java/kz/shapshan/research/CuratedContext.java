package kz.shapshan.research;

import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.*;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

@Service
public class CuratedContext {
    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final JsonNode dataset;

    public CuratedContext(JdbcTemplate db, ObjectMapper json) throws java.io.IOException {
        this.db = db;
        this.json = json;
        try (var input = new ClassPathResource("research/curated-context.json").getInputStream()) {
            dataset = json.readTree(input.readAllBytes());
        }
    }

    @Transactional(timeout = 10)
    public void enrich(UUID content) {
        String work =
                db.queryForObject(
                        "SELECT work_id FROM content_items WHERE id=?", String.class, content);
        for (var entry : dataset) {
            if (!work.equals(entry.path("workId").asString())) continue;
            UUID source = UUID.randomUUID();
            int inserted =
                    db.update(
                            "INSERT INTO"
                                + " sources(id,content_id,provider,external_id,url,retrieved_at,policy)"
                                + " VALUES (?,?,'CURATED',?,?,?,'CURATED_ORIGINAL_2026_12_01') ON"
                                + " CONFLICT DO NOTHING",
                            source,
                            content,
                            "curated-" + work,
                            entry.path("url").asString(),
                            Timestamp.from(Instant.parse(entry.path("reviewedAt").asString())));
            if (inserted == 1)
                db.update(
                        "INSERT INTO"
                            + " evidence_records(id,source_id,field,value,evidence_type,storage_eligible,ai_eligible,publication_eligible,category)"
                            + " VALUES"
                            + " (?,?,?,?::jsonb,'SOURCE_SUPPORTED_METADATA',true,true,true,'CONTEXT')",
                        UUID.randomUUID(),
                        source,
                        entry.path("field").asString(),
                        json.writeValueAsString(entry.path("value").asString()));
        }
    }
}
