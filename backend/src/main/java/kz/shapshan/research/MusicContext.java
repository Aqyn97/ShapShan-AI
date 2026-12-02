package kz.shapshan.research;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

/** Original project wording, agent-reviewed against recording/relationship documentation. */
@Service
public class MusicContext {
    private final JdbcTemplate db;
    private final ObjectMapper json;

    public MusicContext(JdbcTemplate db, ObjectMapper json) {
        this.db = db;
        this.json = json;
    }

    @Transactional(timeout = 10)
    public void enrich(UUID content) {
        String recording =
                db.queryForObject(
                        "SELECT recording_mbid::text FROM content_items WHERE id=? AND"
                                + " content_type='MUSIC'",
                        String.class,
                        content);
        if (!Set.of("bb755129-bde5-4cb5-b3df-d6fe2cfeb9f4").contains(recording)) return;
        UUID source = UUID.randomUUID();
        int created =
                db.update(
                        "INSERT INTO"
                            + " sources(id,content_id,provider,external_id,url,retrieved_at,policy,content_type)"
                            + " VALUES"
                            + " (?,?,'CURATED',?,'https://musicbrainz.org/doc/Recording',?,'CURATED_MUSIC_ORIGINAL_2026_12_02','MUSIC')"
                            + " ON CONFLICT DO NOTHING",
                        source,
                        content,
                        "curated-recording:" + recording,
                        Timestamp.from(Instant.parse("2026-12-02T00:00:00Z")));
        if (created == 1)
            db.update(
                    "INSERT INTO"
                        + " evidence_records(id,source_id,field,value,evidence_type,ai_eligible,category)"
                        + " VALUES (?,?,"
                        + " 'musicIdentityContext',?::jsonb,'SOURCE_SUPPORTED_METADATA',true,'CONTEXT')",
                    UUID.randomUUID(),
                    source,
                    json.writeValueAsString(
                            "A recording and a composition are different catalog entities."
                                + " Composition-level composer and lyricist credits describe the"
                                + " linked work. Release-level credits describe that release and do"
                                + " not establish recording-level production credits."));
    }
}
