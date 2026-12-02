package kz.shapshan.music;

import kz.shapshan.shared.ApiFailure;

import org.springframework.core.env.Environment;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import tools.jackson.core.StreamReadConstraints;
import tools.jackson.databind.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.*;
import java.util.Arrays;
import java.util.concurrent.Semaphore;

@Component
public class MusicHttpClient {
    private final MusicProperties config;
    private final RestClient client;
    private final ObjectMapper mapper;
    private final boolean contactConfigured;
    private final Semaphore slots = new Semaphore(2);
    private long nextRequest;
    private long backoffUntil;

    public MusicHttpClient(MusicProperties config, Environment environment) {
        this.config = config;
        URI base = config.baseUrl();
        boolean fixture =
                Arrays.stream(environment.getActiveProfiles())
                        .anyMatch(p -> p.equals("test") || p.equals("fixture"));
        boolean productionHost =
                "https".equals(base.getScheme())
                        && "musicbrainz.org".equals(base.getHost())
                        && base.getPort() == -1;
        boolean testHost =
                fixture && "http".equals(base.getScheme()) && "127.0.0.1".equals(base.getHost());
        if ((!productionHost && !testHost)
                || base.getUserInfo() != null
                || base.getQuery() != null
                || base.getFragment() != null
                || !base.getPath().equals("/ws/2/"))
            throw new IllegalArgumentException("Unapproved provider origin");
        if (config.interval().isNegative()
                || (!fixture && config.interval().toMillis() < 1000)
                || config.timeout().toMillis() < 100
                || config.timeout().toSeconds() > 10
                || config.maxBytes() < 1024
                || config.maxBytes() > 2_097_152)
            throw new IllegalArgumentException("Unsafe provider limits");
        String agent = config.userAgent() == null ? "" : config.userAgent();
        contactConfigured =
                fixture
                        || (agent.contains("ShapShan")
                                && agent.matches(
                                        ".*[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}.*")
                                && !agent.contains("example.com")
                                && !agent.contains("noreply"));
        if (!contactConfigured)
            org.slf4j.LoggerFactory.getLogger(MusicHttpClient.class)
                    .warn("event=provider_disabled reason=operator_contact_required");
        var http =
                HttpClient.newBuilder()
                        .connectTimeout(config.timeout())
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(config.timeout());
        client =
                RestClient.builder()
                        .requestFactory(factory)
                        .defaultHeader("User-Agent", config.userAgent())
                        .build();
        var jsonFactory =
                tools.jackson.core.json.JsonFactory.builder()
                        .streamReadConstraints(
                                StreamReadConstraints.builder()
                                        .maxNestingDepth(30)
                                        .maxStringLength(100_000)
                                        .maxNumberLength(30)
                                        .build())
                        .build();
        mapper = tools.jackson.databind.json.JsonMapper.builder(jsonFactory).build();
    }

    public JsonNode get(URI uri) {
        if (!contactConfigured)
            throw new ApiFailure(
                    503, "Music discovery is not configured yet. Please try again later.");
        if (!config.baseUrl().getScheme().equals(uri.getScheme())
                || !config.baseUrl().getAuthority().equals(uri.getAuthority())
                || uri.getUserInfo() != null
                || uri.getFragment() != null
                || !uri.getPath().matches("/ws/2/(recording|(?:recording|release)/[0-9a-f-]{36})")
                || (uri.getRawQuery() != null && uri.getRawQuery().length() > 3000))
            throw new ApiFailure(400, "Unapproved provider destination.");
        if (!slots.tryAcquire())
            throw new ApiFailure(503, "The music provider is busy. Please retry shortly.", 2);
        try {
            return exchange(uri);
        } finally {
            slots.release();
        }
    }

    private JsonNode exchange(URI uri) {
        pace();
        try {
            return client.get()
                    .uri(uri)
                    .exchange(
                            (request, response) -> {
                                int status = response.getStatusCode().value();
                                if (status == 429 || status == 503) {
                                    long seconds =
                                            kz.shapshan.integrations.OpenLibraryClient.retrySeconds(
                                                    response.getHeaders().getFirst("Retry-After"));
                                    synchronized (this) {
                                        long now = System.currentTimeMillis();
                                        long representable =
                                                Math.min(seconds, (Long.MAX_VALUE - now) / 1000);
                                        backoffUntil =
                                                Math.max(backoffUntil, now + representable * 1000);
                                    }
                                    throw new ApiFailure(
                                            503,
                                            "MusicBrainz is temporarily unavailable. Please retry"
                                                    + " later.",
                                            seconds);
                                }
                                if (status >= 300 && status < 400)
                                    throw new ApiFailure(
                                            409,
                                            "MusicBrainz redirected this identifier. Select its"
                                                    + " current recording identifier directly.");
                                if (status == 404)
                                    throw new ApiFailure(
                                            404, "No matching recording metadata was found.");
                                if (status != 200) throw unavailable();
                                if (response.getHeaders().getContentLength() > config.maxBytes())
                                    throw unavailable();
                                byte[] bytes = response.getBody().readNBytes(config.maxBytes() + 1);
                                if (bytes.length > config.maxBytes()) throw unavailable();
                                JsonNode node = mapper.readTree(bytes);
                                if (node == null || !node.isObject()) throw unavailable();
                                return node;
                            });
        } catch (ApiFailure ex) {
            throw ex;
        } catch (Exception ex) {
            throw unavailable();
        }
    }

    private void pace() {
        while (true) {
            long wait;
            synchronized (this) {
                long now = System.currentTimeMillis();
                if (now < backoffUntil)
                    throw new ApiFailure(
                            503,
                            "MusicBrainz requested a pause. Please retry later.",
                            Math.max(1, (backoffUntil - now + 999) / 1000));
                wait = nextRequest - now;
                if (wait <= 0) {
                    nextRequest = now + config.interval().toMillis();
                    return;
                }
            }
            // Do not hold the monitor while waiting: an in-flight response must be able
            // to publish Retry-After before this caller rechecks admission.
            try {
                Thread.sleep(wait);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw unavailable();
            }
        }
    }

    public URI uri(String path) {
        return config.baseUrl().resolve(path);
    }

    public static ApiFailure unavailable() {
        return new ApiFailure(
                502, "MusicBrainz could not return usable metadata. Please try again.", 5);
    }
}
