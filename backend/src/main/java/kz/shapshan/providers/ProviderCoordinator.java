package kz.shapshan.providers;

import kz.shapshan.shared.ApiFailure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.*;

@Service
public class ProviderCoordinator implements ProviderGate {
    private final JdbcTemplate db;
    private final TransactionTemplate tx;

    public ProviderCoordinator(JdbcTemplate db, PlatformTransactionManager manager) {
        this.db = db;
        tx = new TransactionTemplate(manager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        tx.setTimeout(2);
    }

    /** Only this short admission transaction holds the provider row lock, never an HTTP call. */
    long claim(String provider, long interval) {
        ProviderGate.check(provider);
        if (interval < 0 || interval > 60000)
            throw new IllegalArgumentException("Unsafe pacing interval");
        return tx.execute(
                status -> {
                    var row =
                            db.queryForMap(
                                    "SELECT CASE WHEN paused_until='infinity' THEN 3153600000 ELSE"
                                            + " greatest(0,ceil(extract(epoch FROM"
                                            + " paused_until-clock_timestamp())))::bigint END"
                                            + " pause_seconds, greatest(0,ceil(extract(epoch FROM"
                                            + " next_allowed_at-clock_timestamp())*1000))::bigint"
                                            + " wait_ms FROM provider_control WHERE provider=? FOR"
                                            + " UPDATE",
                                    provider);
                    long paused = ((Number) row.get("pause_seconds")).longValue();
                    if (paused > 0) throw ProviderGate.paused(provider, paused);
                    long wait = ((Number) row.get("wait_ms")).longValue();
                    if (wait > 0) return wait;
                    db.update(
                            "UPDATE provider_control SET next_allowed_at=clock_timestamp()+(? *"
                                    + " interval '1 millisecond') WHERE provider=?",
                            interval,
                            provider);
                    return 0L;
                });
    }

    public void await(String provider, long interval) {
        if (TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("Provider calls must be outside database transactions");
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(10);
        while (true) {
            long wait = claim(provider, interval);
            if (wait == 0) return;
            if (System.nanoTime() >= deadline)
                throw new ApiFailure(
                        503,
                        "Provider admission is busy. Please retry shortly.",
                        2,
                        "LOCAL_CAPACITY");
            try {
                Thread.sleep(Math.min(wait, 1000));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ApiFailure(503, "Provider admission interrupted.", 2, "LOCAL_CAPACITY");
            }
        }
    }

    public void pause(String provider, long seconds) {
        ProviderGate.check(provider);
        tx.executeWithoutResult(
                status -> {
                    if (seconds > 3153600000L)
                        db.update(
                                "UPDATE provider_control SET paused_until='infinity' WHERE"
                                        + " provider=?",
                                provider);
                    else
                        db.update(
                                "UPDATE provider_control SET"
                                    + " paused_until=greatest(paused_until,clock_timestamp()+(? *"
                                    + " interval '1 second')) WHERE provider=?",
                                Math.max(1, seconds),
                                provider);
                });
    }
}
