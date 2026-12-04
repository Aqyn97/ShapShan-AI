package kz.shapshan.providers;

/** Normalized serialized-byte budget plus a minimum per entry, not a measured JVM heap estimate. */
public final class CacheBudget {
    private static final tools.jackson.databind.ObjectMapper JSON =
            new tools.jackson.databind.json.JsonMapper();

    private CacheBudget() {}

    public static int weight(Object value, int minimum) {
        return Math.max(minimum, JSON.writeValueAsBytes(value).length);
    }
}
