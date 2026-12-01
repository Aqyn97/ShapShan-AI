package kz.shapshan.research;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.*;
import java.util.*;

@Service
public class AiQuota {
    private final JdbcTemplate db;
    private final Clock clock;
    private final io.micrometer.core.instrument.MeterRegistry metrics;

    public AiQuota(
            JdbcTemplate db, Clock clock, io.micrometer.core.instrument.MeterRegistry metrics) {
        this.db = db;
        this.clock = clock;
        this.metrics = metrics;
    }

    @Transactional(timeout = 10)
    public boolean reserve(ResearchStore.Lease lease, int estimate) {
        if (estimate < 0 || estimate > 4000) return false;
        db.queryForObject("SELECT pg_advisory_xact_lock(732191)", Object.class);
        var now = Timestamp.from(clock.instant());
        if (!Boolean.TRUE.equals(
                db.queryForObject(
                        "SELECT EXISTS(SELECT 1 FROM research_jobs WHERE id=? AND worker_id=? AND"
                                + " fence=? AND lease_until>?)",
                        Boolean.class,
                        lease.id(),
                        lease.worker(),
                        lease.fence(),
                        now))) return false;
        if (Boolean.TRUE.equals(
                db.queryForObject(
                        "SELECT EXISTS(SELECT 1 FROM ai_reservations WHERE job_id=?)",
                        Boolean.class,
                        lease.id()))) return false;
        if (Boolean.TRUE.equals(
                db.queryForObject(
                        "SELECT EXISTS(SELECT 1 FROM research_control WHERE ai_pause_until>?)",
                        Boolean.class,
                        now))) return false;
        if (db.queryForObject(
                        "SELECT count(*) FROM ai_reservations WHERE reserved_at>=?",
                        Integer.class,
                        Timestamp.from(
                                clock.instant()
                                        .atZone(ZoneOffset.UTC)
                                        .toLocalDate()
                                        .atStartOfDay(ZoneOffset.UTC)
                                        .toInstant()))
                >= 20) return false;
        if (db.queryForObject(
                        "SELECT count(*) FROM ai_reservations WHERE outcome='RESERVED' OR"
                                + " reserved_at>?",
                        Integer.class,
                        Timestamp.from(clock.instant().minusSeconds(60)))
                > 0) return false;
        db.update(
                "INSERT INTO ai_reservations(job_id,reserved_at,outcome,input_estimate) VALUES"
                        + " (?,?,'RESERVED',?)",
                lease.id(),
                now,
                estimate);
        metrics.counter("research.quota", "outcome", "reserved").increment();
        return true;
    }

    @Transactional
    public void outcome(UUID job, String state, Integer input, Integer output) {
        if (!Set.of("SUCCEEDED", "REJECTED", "UNKNOWN").contains(state))
            throw new IllegalArgumentException();
        int changed =
                db.update(
                        "UPDATE ai_reservations SET outcome=?,input_tokens=?,output_tokens=? WHERE"
                                + " job_id=? AND outcome='RESERVED'",
                        state,
                        input,
                        output,
                        job);
        if (changed > 0) metrics.counter("research.ai_outcome", "outcome", state).increment();
    }

    @Transactional
    public void pause(long seconds) {
        if (seconds > 3153600000L) {
            db.update(
                    "UPDATE research_control SET ai_pause_until='infinity'::timestamptz WHERE"
                            + " id=1");
            return;
        }
        long bounded = Math.max(1, seconds);
        db.update(
                "UPDATE research_control SET ai_pause_until=greatest(coalesce(ai_pause_until,?),?)"
                        + " WHERE id=1",
                Timestamp.from(clock.instant()),
                Timestamp.from(clock.instant().plusSeconds(bounded)));
    }
}
