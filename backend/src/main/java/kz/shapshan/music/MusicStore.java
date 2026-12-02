package kz.shapshan.music;

import kz.shapshan.research.ResearchStore;
import kz.shapshan.shared.ApiFailure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.sql.Timestamp;
import java.util.*;

@Repository
public class MusicStore {
    public static final String POLICY = "MUSICBRAINZ_CORE_CC0_2026_12_02";
    private final JdbcTemplate db;
    private final ObjectMapper json;

    public MusicStore(JdbcTemplate db, ObjectMapper json) {
        this.db = db;
        this.json = json;
    }

    @Transactional(timeout = 10)
    public UUID persist(MusicMetadata m) {
        UUID proposed = UUID.randomUUID();
        int created =
                db.update(
                        "INSERT INTO"
                            + " content_items(id,content_type,recording_mbid,title,retrieved_at)"
                            + " VALUES (?,'MUSIC',?,?,?) ON CONFLICT(recording_mbid) DO NOTHING",
                        proposed,
                        m.recordingId(),
                        m.title(),
                        Timestamp.from(m.retrievedAt()));
        UUID content =
                db.queryForObject(
                        "SELECT id FROM content_items WHERE recording_mbid=? FOR UPDATE",
                        UUID.class,
                        m.recordingId());
        if (created == 0) return content;
        db.update(
                "INSERT INTO"
                    + " music_recordings(content_id,recording_mbid,duration_ms,disambiguation,coverage)"
                    + " VALUES (?,?,?,?,?::jsonb)",
                content,
                m.recordingId(),
                m.durationMs(),
                m.disambiguation(),
                encode(m.coverage()));
        var artists = new TreeSet<UUID>();
        m.artistCredits().forEach(a -> artists.add(a.artistId()));
        m.credits().forEach(c -> artists.add(c.artistId()));
        for (var artist : artists)
            db.update("INSERT INTO music_artists VALUES (?) ON CONFLICT DO NOTHING", artist);
        int position = 0;
        for (var a : m.artistCredits())
            db.update(
                    "INSERT INTO music_artist_credits VALUES (?,?,?,?,?,?)",
                    content,
                    position++,
                    a.artistId(),
                    a.artistName(),
                    a.creditedName(),
                    a.joinPhrase());
        for (var w : m.works())
            db.update(
                    "INSERT INTO music_works VALUES (?,?,?,?::jsonb)",
                    content,
                    w.id(),
                    w.title(),
                    encode(w.performance()));
        // Different recordings can share groups in opposite provider order.
        for (var group :
                m.releases().stream()
                        .map(MusicMetadata.Release::releaseGroupId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .sorted()
                        .toList())
            db.update("INSERT INTO music_release_groups VALUES (?) ON CONFLICT DO NOTHING", group);
        for (var r : m.releases()) {
            db.update(
                    "INSERT INTO music_releases VALUES (?,?,?,?,?,?,?)",
                    content,
                    r.id(),
                    r.title(),
                    r.date(),
                    r.releaseGroupId(),
                    r.releaseGroupTitle(),
                    r.primaryType());
        }
        var sourceIds = new HashMap<String, UUID>();
        for (var s : m.sources()) {
            UUID source = UUID.randomUUID();
            sourceIds.put(s.entityType() + ":" + s.entityId(), source);
            db.update(
                    "INSERT INTO"
                        + " sources(id,content_id,provider,external_id,url,retrieved_at,policy,content_type)"
                        + " VALUES (?,?,'MUSICBRAINZ',?,?,?,?,'MUSIC')",
                    source,
                    content,
                    s.entityType() + ":" + s.entityId(),
                    "https://musicbrainz.org/" + s.entityType() + "/" + s.entityId(),
                    Timestamp.from(s.retrievedAt()),
                    POLICY);
            s.fields()
                    .forEach(
                            (field, value) -> {
                                boolean credit = field.startsWith("credit.");
                                boolean inference =
                                        credit
                                                && value instanceof MusicMetadata.Credit c
                                                && Set.of(
                                                                "composer",
                                                                "lyricist",
                                                                "writer",
                                                                "producer",
                                                                "co-producer")
                                                        .contains(c.role())
                                                && !c.scope().equals("RELEASE");
                                db.update(
                                        "INSERT INTO"
                                            + " evidence_records(id,source_id,field,value,evidence_type,ai_eligible,category)"
                                            + " VALUES"
                                            + " (?,?,?,?::jsonb,'SOURCE_SUPPORTED_METADATA',?,?)",
                                        UUID.randomUUID(),
                                        source,
                                        field,
                                        encode(value),
                                        inference,
                                        credit ? "CONTEXT" : "BIBLIOGRAPHIC");
                            });
        }
        for (var c : m.credits()) {
            UUID source = sourceIds.get(c.scope().toLowerCase(Locale.ROOT) + ":" + c.entityId());
            if (source == null) throw new IllegalArgumentException("Credit has no scoped source");
            db.update(
                    "INSERT INTO"
                        + " music_credits(content_id,credit_key,scope,entity_mbid,recording_ref,work_ref,release_ref,artist_mbid,role,relationship_type_id,source_id,detail)"
                        + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?::jsonb)",
                    content,
                    ResearchStore.hash(encode(c)),
                    c.scope(),
                    c.entityId(),
                    c.scope().equals("RECORDING") ? c.entityId() : null,
                    c.scope().equals("WORK") ? c.entityId() : null,
                    c.scope().equals("RELEASE") ? c.entityId() : null,
                    c.artistId(),
                    c.role(),
                    c.relationshipTypeId(),
                    source,
                    encode(c));
        }
        return content;
    }

    @Transactional(readOnly = true)
    public MusicDetails find(UUID content) {
        var roots =
                db.queryForList(
                        "SELECT c.*,m.duration_ms,m.disambiguation,m.coverage::text FROM"
                            + " content_items c JOIN music_recordings m ON m.content_id=c.id WHERE"
                            + " c.id=? AND c.content_type='MUSIC'",
                        content);
        if (roots.isEmpty())
            throw new ApiFailure(404, "Recording not found. Select an exact music result first.");
        var r = roots.getFirst();
        var artists =
                db.query(
                        "SELECT * FROM music_artist_credits WHERE content_id=? ORDER BY position",
                        (x, n) ->
                                new MusicMetadata.ArtistCredit(
                                        x.getObject("artist_mbid", UUID.class),
                                        x.getString("artist_name"),
                                        x.getString("credited_name"),
                                        x.getString("join_phrase")),
                        content);
        var works =
                db.query(
                        "SELECT * FROM music_works WHERE content_id=? ORDER BY work_mbid",
                        (x, n) ->
                                new MusicMetadata.Work(
                                        x.getObject("work_mbid", UUID.class),
                                        x.getString("title"),
                                        json.readValue(
                                                x.getString("performance"),
                                                new TypeReference<Map<String, Object>>() {})),
                        content);
        var releases =
                db.query(
                        "SELECT * FROM music_releases WHERE content_id=? ORDER BY release_mbid",
                        (x, n) ->
                                new MusicMetadata.Release(
                                        x.getObject("release_mbid", UUID.class),
                                        x.getString("title"),
                                        x.getString("release_date"),
                                        x.getObject("release_group_mbid", UUID.class),
                                        x.getString("release_group_title"),
                                        x.getString("primary_type")),
                        content);
        var credits =
                db.query(
                        "SELECT detail::text FROM music_credits WHERE content_id=? ORDER BY"
                                + " scope,entity_mbid,role,artist_mbid",
                        (x, n) -> json.readValue(x.getString(1), MusicMetadata.Credit.class),
                        content);
        return new MusicDetails(
                content,
                "MUSIC",
                (UUID) r.get("recording_mbid"),
                (String) r.get("title"),
                (Long) r.get("duration_ms"),
                (String) r.get("disambiguation"),
                artists,
                works,
                releases,
                credits,
                json.readValue((String) r.get("coverage"), new TypeReference<List<String>>() {}),
                ((Timestamp) r.get("retrieved_at")).toInstant());
    }

    private String encode(Object value) {
        return json.writeValueAsString(value);
    }
}
