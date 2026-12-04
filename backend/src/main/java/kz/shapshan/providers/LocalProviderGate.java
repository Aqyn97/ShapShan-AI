package kz.shapshan.providers;

import java.util.*;

/** Isolated HTTP-unit-test admission; the Spring application injects PostgreSQL coordination. */
public final class LocalProviderGate implements ProviderGate {
    private final Map<String, long[]> states = new HashMap<>();

    public void await(String provider, long interval) {
        ProviderGate.check(provider);
        while (true) {
            long wait;
            synchronized (this) {
                var state = states.computeIfAbsent(provider, p -> new long[2]);
                long now = System.currentTimeMillis();
                if (state[1] > now)
                    throw ProviderGate.paused(provider, Math.max(1, (state[1] - now + 999) / 1000));
                wait = state[0] - now;
                if (wait <= 0) {
                    state[0] = now + interval;
                    return;
                }
            }
            try {
                Thread.sleep(wait);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw ProviderGate.paused(provider, 1);
            }
        }
    }

    public synchronized void pause(String provider, long seconds) {
        ProviderGate.check(provider);
        var state = states.computeIfAbsent(provider, p -> new long[2]);
        long now = System.currentTimeMillis();
        state[1] =
                Math.max(
                        state[1],
                        now + Math.min(Math.max(1, seconds), (Long.MAX_VALUE - now) / 1000) * 1000);
    }
}
