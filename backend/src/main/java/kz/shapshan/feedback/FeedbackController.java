package kz.shapshan.feedback;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import kz.shapshan.research.ResearchStore;
import kz.shapshan.shared.ApiFailure;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/v1/reports")
public class FeedbackController {
    public enum Category {
        INCORRECT_INFORMATION,
        WRONG_IDENTITY,
        MISSING_INFORMATION,
        CONFUSING_EXPLANATION,
        BROKEN_SOURCE
    }

    public record Request(@NotNull Category category) {}

    public record Receipt(String status) {}

    private final JdbcTemplate db;

    public FeedbackController(JdbcTemplate db) {
        this.db = db;
    }

    @PostMapping("/{id}/feedback")
    @Transactional(timeout = 5)
    public ResponseEntity<Receipt> submit(
            @PathVariable UUID id, @Valid @RequestBody Request input, HttpServletRequest request) {
        db.queryForObject("SELECT pg_advisory_xact_lock(732195)", Object.class);
        if (!Boolean.TRUE.equals(
                db.queryForObject(
                        "SELECT EXISTS(SELECT 1 FROM research_reports r WHERE id=? AND NOT"
                                + " EXISTS(SELECT 1 FROM research_withdrawals w WHERE"
                                + " w.report_id=r.id))",
                        Boolean.class,
                        id))) throw new ApiFailure(404, "Report not found or withdrawn.");
        String salt =
                db.queryForObject(
                        "SELECT client_salt::text FROM research_control WHERE id=1", String.class);
        String client = ResearchStore.hash(salt + ":feedback:" + request.getRemoteAddr());
        if (Boolean.TRUE.equals(
                db.queryForObject(
                        "SELECT EXISTS(SELECT 1 FROM report_feedback WHERE report_id=? AND"
                                + " category=? AND client_hash=?)",
                        Boolean.class,
                        id,
                        input.category().name(),
                        client))) return ResponseEntity.accepted().body(new Receipt("RECEIVED"));
        if (db.queryForObject(
                        "SELECT count(*) FROM report_feedback WHERE client_hash=? AND"
                                + " received_at>clock_timestamp()-interval '1 hour'",
                        Integer.class,
                        client)
                >= 5) throw new ApiFailure(429, "Feedback limit reached. Please try later.", 3600);
        if (db.queryForObject(
                        "SELECT count(*) FROM report_feedback WHERE"
                                + " received_at>clock_timestamp()-interval '1 day'",
                        Integer.class)
                >= 1000) throw new ApiFailure(503, "Feedback is temporarily at capacity.", 3600);
        db.update(
                "INSERT INTO report_feedback(id,report_id,category,client_hash) VALUES (?,?,?,?) ON"
                        + " CONFLICT(report_id,category,client_hash) DO NOTHING",
                UUID.randomUUID(),
                id,
                input.category().name(),
                client);
        return ResponseEntity.accepted().body(new Receipt("RECEIVED"));
    }
}
