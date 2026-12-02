package kz.shapshan.research;

import kz.shapshan.shared.ApiFailure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;

import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;

@Service
public class ResearchStore {
    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final Clock clock;
    private final io.micrometer.core.instrument.MeterRegistry metrics;

    public ResearchStore(
            JdbcTemplate db,
            ObjectMapper json,
            Clock clock,
            io.micrometer.core.instrument.MeterRegistry metrics) {
        this.db = db;
        this.json = json;
        this.clock = clock;
        this.metrics = metrics;
    }

    public record Ticket(UUID jobId, UUID reportId, String state, boolean reused) {
        public Ticket(UUID jobId, UUID reportId, String state) {
            this(jobId, reportId, state, false);
        }
    }

    public record Lease(
            UUID id, UUID contentId, UUID snapshotId, String mode, UUID worker, long fence) {}

    public record Fact(
            UUID id,
            String field,
            Object value,
            String url,
            String policy,
            Instant retrievedAt,
            String category,
            boolean aiEligible) {}

    public record Report(
            UUID id,
            UUID contentId,
            String title,
            int version,
            String generationMode,
            Instant createdAt,
            String limitation,
            List<Fact> claims,
            String contentType) {}

    public record Job(
            UUID id,
            UUID contentId,
            String state,
            Instant createdAt,
            Instant updatedAt,
            UUID reportId,
            String failure) {}

    private Timestamp now() {
        return Timestamp.from(clock.instant());
    }

    private void lock() {
        db.queryForObject("SELECT pg_advisory_xact_lock(732190)", Object.class);
    }

    public static String hash(String s) {
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(s.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Transactional(timeout = 10)
    public Ticket submit(UUID content, boolean enrich, String client) {
        lock();
        if (!Boolean.TRUE.equals(
                db.queryForObject(
                        "SELECT EXISTS(SELECT 1 FROM content_items WHERE id=?)",
                        Boolean.class,
                        content))) throw new ApiFailure(404, "Content not found.");
        UUID snapshot = createSnapshot(content);
        String fingerprint =
                db.queryForObject(
                        "SELECT fingerprint FROM research_snapshots WHERE id=?",
                        String.class,
                        snapshot);
        var active =
                db.queryForList(
                        "SELECT id,state FROM research_jobs WHERE content_id=? AND mode=? AND state"
                                + " NOT IN ('COMPLETED','FAILED') AND (snapshot_id=? OR state IN"
                                + " ('QUEUED','FETCHING')) ORDER BY created_at LIMIT 1",
                        content,
                        enrich ? "ENRICH" : "FACTS_ONLY",
                        snapshot);
        if (!active.isEmpty())
            return new Ticket(
                    (UUID) active.getFirst().get("id"),
                    null,
                    (String) active.getFirst().get("state"),
                    true);
        String key =
                hash(
                        content
                                + ":"
                                + fingerprint
                                + ":"
                                + db.queryForObject(
                                        "SELECT count(*) FROM research_withdrawals w JOIN"
                                                + " research_reports r ON r.id=w.report_id WHERE"
                                                + " r.content_id=?",
                                        Integer.class,
                                        content)
                                + ":"
                                + (enrich
                                        ? "ENRICH:" + clock.instant().getEpochSecond() / 3600
                                        : "FACTS"));
        var existing =
                db.queryForList(
                        "SELECT j.id,j.state,r.id report_id FROM research_jobs j LEFT JOIN"
                                + " research_reports r ON r.job_id=j.id WHERE request_key=?",
                        key);
        if (!existing.isEmpty()) {
            var e = existing.getFirst();
            return new Ticket(
                    (UUID) e.get("id"), (UUID) e.get("report_id"), (String) e.get("state"), true);
        }
        {
            var cached =
                    db.queryForList(
                            "SELECT id FROM research_reports r WHERE content_id=? AND snapshot_id=?"
                                    + " AND (?=false OR generation_mode='AI_ORGANIZED') AND NOT"
                                    + " EXISTS(SELECT 1 FROM research_withdrawals w WHERE"
                                    + " w.report_id=r.id) ORDER BY version DESC LIMIT 1",
                            content,
                            snapshot,
                            enrich);
            if (!cached.isEmpty())
                return new Ticket(null, (UUID) cached.getFirst().get("id"), "COMPLETED", true);
        }
        String salt =
                db.queryForObject(
                        "SELECT client_salt::text FROM research_control WHERE id=1", String.class);
        String clientHash = hash(salt + ":" + client);
        if (db.queryForObject(
                        "SELECT count(*) FROM research_jobs WHERE client_hash=? AND created_at>?",
                        Integer.class,
                        clientHash,
                        Timestamp.from(clock.instant().minusSeconds(3600)))
                >= 5)
            throw new ApiFailure(429, "Research admission limit reached. Try later.", 3600);
        if (db.queryForObject(
                        "SELECT count(*) FROM research_jobs WHERE state NOT IN"
                                + " ('COMPLETED','FAILED')",
                        Integer.class)
                >= 20) throw new ApiFailure(503, "Research queue is full. Try later.", 30);
        UUID job = UUID.randomUUID();
        db.update(
                "INSERT INTO"
                    + " research_jobs(id,content_id,snapshot_id,request_key,mode,state,created_at,updated_at,next_attempt_at,client_hash)"
                    + " VALUES (?,?,?,?,?,'QUEUED',?,?,?,?)",
                job,
                content,
                snapshot,
                key,
                enrich ? "ENRICH" : "FACTS_ONLY",
                now(),
                now(),
                now(),
                clientHash);
        return new Ticket(job, null, "QUEUED");
    }

    private UUID createSnapshot(UUID content) {
        var rows =
                db.queryForList(
                        "SELECT"
                            + " e.id,e.field,e.value::text,s.url,s.policy,s.retrieved_at,e.ai_eligible,e.category"
                            + " FROM evidence_records e JOIN sources s ON s.id=e.source_id WHERE"
                            + " s.content_id=? AND e.storage_eligible AND e.publication_eligible"
                            + " ORDER BY e.id",
                        content);
        if (rows.size() > 100)
            throw new ApiFailure(422, "Too much evidence for this report version.");
        String fingerprint =
                hash(
                        json.writeValueAsString(
                                        rows.stream()
                                                .map(
                                                        r ->
                                                                List.of(
                                                                        r.get("id").toString(),
                                                                        r.get("field"),
                                                                        r.get("value"),
                                                                        r.get("url"),
                                                                        r.get("policy"),
                                                                        ((Timestamp)
                                                                                        r.get(
                                                                                                "retrieved_at"))
                                                                                .toInstant()
                                                                                .toString(),
                                                                        r.get("ai_eligible"),
                                                                        r.get("category")))
                                                .toList())
                                + (contentType(content).equals("MUSIC")
                                        ? ":type-MUSIC:scope-recording:language-en:schema1:prompt-music1:validation1:model-gpt-oss-20b"
                                        : ":scope-work:language-en:schema1:prompt3:validation1:model-gpt-oss-20b"));
        UUID proposed = UUID.randomUUID();
        db.update(
                "INSERT INTO research_snapshots VALUES (?,?,?,?) ON"
                        + " CONFLICT(content_id,fingerprint) DO NOTHING",
                proposed,
                content,
                fingerprint,
                now());
        UUID snapshot =
                db.queryForObject(
                        "SELECT id FROM research_snapshots WHERE content_id=? AND fingerprint=?",
                        UUID.class,
                        content,
                        fingerprint);
        for (var r : rows)
            db.update(
                    "INSERT INTO research_snapshot_evidence VALUES (?,?,?,?,?,?::jsonb,?,?,?,"
                            + " ?,true) ON CONFLICT DO NOTHING",
                    snapshot,
                    content,
                    r.get("id"),
                    r.get("url"),
                    r.get("field"),
                    r.get("value"),
                    r.get("policy"),
                    r.get("retrieved_at"),
                    r.get("category"),
                    r.get("ai_eligible"));
        return snapshot;
    }

    @Transactional(timeout = 10)
    public Lease refreshSnapshot(Lease l) {
        lock();
        var owned =
                db.queryForList(
                        "SELECT id FROM research_jobs WHERE id=? AND worker_id=? AND fence=? AND"
                                + " lease_until>? AND state='FETCHING' FOR UPDATE",
                        l.id(),
                        l.worker(),
                        l.fence(),
                        now());
        if (owned.isEmpty()) throw new ApiFailure(409, "Research lease expired.");
        UUID snapshot = createSnapshot(l.contentId());
        db.update("UPDATE research_jobs SET snapshot_id=? WHERE id=?", snapshot, l.id());
        return new Lease(l.id(), l.contentId(), snapshot, l.mode(), l.worker(), l.fence());
    }

    @Transactional(timeout = 10)
    public Optional<Lease> acquire(UUID worker) {
        lock();
        db.update(
                "UPDATE ai_reservations SET outcome='UNKNOWN' WHERE outcome='RESERVED' AND job_id"
                        + " IN (SELECT id FROM research_jobs WHERE lease_until<?)",
                now());
        int recovered =
                db.update(
                        "UPDATE research_jobs SET state=CASE WHEN attempts>=3 THEN 'FAILED' ELSE"
                            + " 'QUEUED' END,failure=CASE WHEN attempts>=3 THEN 'RETRY_LIMIT' ELSE"
                            + " NULL END,worker_id=NULL,lease_until=NULL,updated_at=? WHERE state"
                            + " IN ('FETCHING','GENERATING','VALIDATING') AND lease_until<?",
                        now(),
                        now());
        if (recovered > 0) metrics.counter("research.lease_recovery").increment(recovered);
        if (db.queryForObject(
                        "SELECT count(*) FROM research_jobs WHERE state IN"
                                + " ('FETCHING','GENERATING','VALIDATING')",
                        Integer.class)
                >= 2) return Optional.empty();
        var jobs =
                db.queryForList(
                        "SELECT id FROM research_jobs WHERE state='QUEUED' AND next_attempt_at<=?"
                                + " ORDER BY created_at FOR UPDATE SKIP LOCKED LIMIT 1",
                        now());
        if (jobs.isEmpty()) return Optional.empty();
        UUID id = (UUID) jobs.getFirst().get("id");
        return Optional.ofNullable(
                db.queryForObject(
                        "UPDATE research_jobs SET"
                            + " state='FETCHING',worker_id=?,lease_until=?,fence=fence+1,attempts=attempts+1,updated_at=?"
                            + " WHERE id=? RETURNING *",
                        (rs, n) ->
                                new Lease(
                                        id,
                                        rs.getObject("content_id", UUID.class),
                                        rs.getObject("snapshot_id", UUID.class),
                                        rs.getString("mode"),
                                        worker,
                                        rs.getLong("fence")),
                        worker,
                        Timestamp.from(clock.instant().plusSeconds(90)),
                        now(),
                        id));
    }

    @Transactional(readOnly = true)
    public List<Fact> facts(UUID snapshot) {
        return db.query(
                "SELECT * FROM research_snapshot_evidence WHERE snapshot_id=? ORDER BY evidence_id",
                (r, n) ->
                        new Fact(
                                r.getObject("evidence_id", UUID.class),
                                r.getString("field"),
                                json.readValue(r.getString("value"), Object.class),
                                r.getString("source_url"),
                                r.getString("policy"),
                                r.getTimestamp("retrieved_at").toInstant(),
                                r.getString("category"),
                                r.getBoolean("ai_eligible")),
                snapshot);
    }

    @Transactional
    public boolean stage(Lease l, String stage) {
        if (!Set.of("GENERATING", "VALIDATING").contains(stage))
            throw new IllegalArgumentException();
        return db.update(
                        "UPDATE research_jobs SET state=?,updated_at=? WHERE id=? AND worker_id=?"
                                + " AND fence=? AND lease_until>? AND state IN"
                                + " ('FETCHING','GENERATING')",
                        stage,
                        now(),
                        l.id(),
                        l.worker(),
                        l.fence(),
                        now())
                == 1;
    }

    @Transactional(timeout = 10)
    public UUID publish(Lease l, List<UUID> evidence, String mode, String limitation) {
        return publish(l, evidence, mode, limitation, null);
    }

    @Transactional(timeout = 10)
    public UUID publish(
            Lease l, List<UUID> evidence, String mode, String limitation, String model) {
        var owned =
                db.queryForList(
                        "SELECT id FROM research_jobs WHERE id=? AND worker_id=? AND fence=? AND"
                                + " lease_until>? AND state='VALIDATING' FOR UPDATE",
                        l.id(),
                        l.worker(),
                        l.fence(),
                        now());
        if (owned.isEmpty()) throw new ApiFailure(409, "Research lease expired.");
        db.queryForObject(
                "SELECT id FROM content_items WHERE id=? FOR UPDATE", UUID.class, l.contentId());
        int version =
                db.queryForObject(
                        "SELECT coalesce(max(version),0)+1 FROM research_reports WHERE"
                                + " content_id=?",
                        Integer.class,
                        l.contentId());
        UUID report = UUID.randomUUID();
        db.update(
                "INSERT INTO research_reports VALUES (?,?,?,?,?,?, '1',?,'1',?,?,?)",
                report,
                l.contentId(),
                l.snapshotId(),
                l.id(),
                version,
                mode,
                contentType(l.contentId()).equals("MUSIC") ? "music1" : "3",
                mode.equals("AI_ORGANIZED") ? model : null,
                now(),
                limitation);
        if (evidence.size() > 100 || new HashSet<>(evidence).size() != evidence.size())
            throw new IllegalArgumentException("Invalid claims");
        int position = 0;
        for (UUID id : evidence)
            db.update(
                    "INSERT INTO research_claims VALUES (?,?,?,?,?)",
                    report,
                    l.contentId(),
                    l.snapshotId(),
                    position++,
                    id);
        db.update(
                "INSERT INTO research_current VALUES (?,?) ON CONFLICT(content_id) DO UPDATE SET"
                        + " report_id=excluded.report_id",
                l.contentId(),
                report);
        if (db.update(
                        "UPDATE research_jobs SET"
                                + " state='COMPLETED',worker_id=NULL,lease_until=NULL,updated_at=?"
                                + " WHERE id=? AND worker_id=? AND fence=? AND lease_until>?",
                        now(),
                        l.id(),
                        l.worker(),
                        l.fence(),
                        now())
                != 1) throw new ApiFailure(409, "Research lease expired before publication.");
        return report;
    }

    @Transactional
    public void retry(Lease l) {
        db.update(
                "UPDATE research_jobs SET state=CASE WHEN attempts>=3 THEN 'FAILED' ELSE 'QUEUED'"
                    + " END,failure='PROCESSING_FAILED',worker_id=NULL,lease_until=NULL,next_attempt_at=?,updated_at=?"
                    + " WHERE id=? AND worker_id=? AND fence=? AND lease_until>?",
                Timestamp.from(clock.instant().plusSeconds(5)),
                now(),
                l.id(),
                l.worker(),
                l.fence(),
                now());
    }

    @Transactional(readOnly = true)
    public Job job(UUID id) {
        var list =
                db.query(
                        "SELECT j.*,r.id report_id FROM research_jobs j LEFT JOIN research_reports"
                                + " r ON r.job_id=j.id WHERE j.id=?",
                        (r, n) ->
                                new Job(
                                        id,
                                        r.getObject("content_id", UUID.class),
                                        r.getString("state"),
                                        r.getTimestamp("created_at").toInstant(),
                                        r.getTimestamp("updated_at").toInstant(),
                                        r.getObject("report_id", UUID.class),
                                        r.getString("failure")),
                        id);
        if (list.isEmpty()) throw new ApiFailure(404, "Research job not found.");
        return list.getFirst();
    }

    @Transactional(readOnly = true)
    public Report report(UUID id) {
        var list =
                db.query(
                        "SELECT r.*,coalesce((SELECT e.value #>> '{}' FROM"
                            + " research_snapshot_evidence e WHERE e.snapshot_id=r.snapshot_id AND"
                            + " e.field='title' AND jsonb_typeof(e.value)='string' ORDER BY"
                            + " (e.source_url LIKE 'https://openlibrary.org/works/%' OR"
                            + " e.source_url LIKE 'https://musicbrainz.org/recording/%')"
                            + " DESC,e.evidence_id LIMIT 1),'Untitled content')"
                            + " title,c.content_type FROM research_reports r JOIN content_items c"
                            + " ON c.id=r.content_id WHERE r.id=? AND NOT EXISTS(SELECT 1 FROM"
                            + " research_withdrawals w WHERE w.report_id=r.id)",
                        (r, n) ->
                                new Report(
                                        id,
                                        r.getObject("content_id", UUID.class),
                                        r.getString("title"),
                                        r.getInt("version"),
                                        r.getString("generation_mode"),
                                        r.getTimestamp("created_at").toInstant(),
                                        r.getString("limitation"),
                                        db.query(
                                                "SELECT e.* FROM research_claims c JOIN"
                                                        + " research_snapshot_evidence e ON"
                                                        + " e.snapshot_id=c.snapshot_id AND"
                                                        + " e.evidence_id=c.evidence_id WHERE"
                                                        + " c.report_id=? ORDER BY c.position",
                                                (e, i) ->
                                                        new Fact(
                                                                e.getObject(
                                                                        "evidence_id", UUID.class),
                                                                e.getString("field"),
                                                                json.readValue(
                                                                        e.getString("value"),
                                                                        Object.class),
                                                                e.getString("source_url"),
                                                                e.getString("policy"),
                                                                e.getTimestamp("retrieved_at")
                                                                        .toInstant(),
                                                                e.getString("category"),
                                                                e.getBoolean("ai_eligible")),
                                                id),
                                        r.getString("content_type")),
                        id);
        if (list.isEmpty()) throw new ApiFailure(404, "Report not found or withdrawn.");
        return list.getFirst();
    }

    public Report current(UUID content) {
        var ids =
                db.queryForList(
                        "SELECT report_id FROM research_current WHERE content_id=?",
                        UUID.class,
                        content);
        if (ids.isEmpty()) throw new ApiFailure(404, "No report published yet.");
        return report(ids.getFirst());
    }

    public String contentType(UUID id) {
        var types =
                db.queryForList(
                        "SELECT content_type FROM content_items WHERE id=?", String.class, id);
        if (types.isEmpty()) throw new ApiFailure(404, "Content not found.");
        return types.getFirst();
    }
}
