package kz.shapshan.research;

import io.micrometer.core.instrument.*;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class ResearchMetrics {
    public ResearchMetrics(JdbcTemplate db, MeterRegistry metrics) {
        for (String state :
                java.util.List.of(
                        "QUEUED", "FETCHING", "GENERATING", "VALIDATING", "COMPLETED", "FAILED"))
            Gauge.builder(
                            "research.jobs",
                            () ->
                                    db.queryForObject(
                                            "SELECT count(*) FROM research_jobs WHERE state=?",
                                            Integer.class,
                                            state))
                    .tag("state", state)
                    .register(metrics);
        Gauge.builder(
                        "research.ai.reservations",
                        () ->
                                db.queryForObject(
                                        "SELECT count(*) FROM ai_reservations WHERE"
                                            + " reserved_at>=(now() AT TIME ZONE 'UTC')::date AT"
                                            + " TIME ZONE 'UTC'",
                                        Integer.class))
                .register(metrics);
    }
}
