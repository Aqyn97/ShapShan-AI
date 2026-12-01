package kz.shapshan.research;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("ai")
public record AiProperties(
        boolean enabled,
        boolean freeOnlyConfirmed,
        String apiKey,
        String provider,
        String model,
        Duration connectTimeout,
        Duration responseTimeout,
        int maxOutputTokens,
        int maxResponseBytes) {
    public AiProperties {
        apiKey = apiKey == null ? "" : apiKey;
        if (!"groq".equals(provider)
                || !"openai/gpt-oss-20b".equals(model)
                || connectTimeout == null
                || responseTimeout == null
                || connectTimeout.toMillis() < 100
                || connectTimeout.toMillis() > 3000
                || responseTimeout.toMillis() < 100
                || responseTimeout.toMillis() > 8000
                || maxOutputTokens < 1
                || maxOutputTokens > 1000
                || maxResponseBytes < 1024
                || maxResponseBytes > 65536)
            throw new IllegalArgumentException("Unapproved AI configuration");
    }

    public static AiProperties defaults(boolean enabled, boolean free, String key) {
        return new AiProperties(
                enabled,
                free,
                key,
                "groq",
                "openai/gpt-oss-20b",
                Duration.ofSeconds(3),
                Duration.ofSeconds(8),
                1000,
                65536);
    }

    @Override
    public String toString() {
        return "AiProperties[redacted]";
    }
}
