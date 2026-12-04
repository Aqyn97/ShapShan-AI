package kz.shapshan.integrations;

import kz.shapshan.configuration.ProviderProperties;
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
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.concurrent.Semaphore;

@Component
public class OpenLibraryClient {
    private final ProviderProperties config;
    private final RestClient client;
    private final ObjectMapper mapper;
    private final boolean contactConfigured;
    private final Semaphore slots = new Semaphore(4);
    private kz.shapshan.providers.ProviderGate gate = new kz.shapshan.providers.LocalProviderGate();
    private boolean enabled = true;

    @org.springframework.beans.factory.annotation.Autowired
    public OpenLibraryClient(
            ProviderProperties config,
            Environment environment,
            kz.shapshan.providers.ProviderCoordinator coordinator) {
        this(config, environment);
        this.gate = coordinator;
        this.enabled = environment.getProperty("provider.enabled", Boolean.class, true);
    }

    public OpenLibraryClient(ProviderProperties config, Environment environment) {
        this.config = config;
        URI base = config.baseUrl();
        boolean fixture =
                Arrays.stream(environment.getActiveProfiles())
                        .anyMatch(p -> p.equals("test") || p.equals("fixture"));
        boolean productionHost =
                "https".equals(base.getScheme())
                        && "openlibrary.org".equals(base.getHost())
                        && base.getPort() == -1;
        boolean testHost =
                fixture && "http".equals(base.getScheme()) && "127.0.0.1".equals(base.getHost());
        if ((!productionHost && !testHost)
                || base.getUserInfo() != null
                || base.getQuery() != null
                || base.getFragment() != null
                || !(base.getPath().isEmpty() || base.getPath().equals("/")))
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
            org.slf4j.LoggerFactory.getLogger(OpenLibraryClient.class)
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
        if (!enabled)
            throw new ApiFailure(
                    503,
                    "Provider discovery is disabled. Previously retrieved reports remain"
                            + " available.",
                    0,
                    "PROVIDER_DISABLED");
        if (!contactConfigured)
            throw new ApiFailure(
                    503, "Book discovery is not configured yet. Please try again later.");
        if (!uri.getScheme().equals(config.baseUrl().getScheme())
                || !uri.getAuthority().equals(config.baseUrl().getAuthority())
                || uri.getUserInfo() != null
                || uri.getFragment() != null)
            throw new ApiFailure(400, "Unapproved provider destination.");
        if (!slots.tryAcquire())
            throw new ApiFailure(503, "The book provider is busy. Please retry shortly.", 2);
        try {
            return exchange(uri, false);
        } finally {
            slots.release();
        }
    }

    private JsonNode exchange(URI uri, boolean redirected) {
        pace();
        try {
            return client.get()
                    .uri(uri)
                    .exchange(
                            (request, response) -> {
                                int status = response.getStatusCode().value();
                                if (status == 429 || status == 503) {
                                    long seconds =
                                            retrySeconds(
                                                    response.getHeaders().getFirst("Retry-After"));
                                    kz.shapshan.providers.ProviderDiagnostics.record(
                                            "OPEN_LIBRARY", "HTTP_" + status, status);
                                    gate.pause("OPEN_LIBRARY", seconds);
                                    throw new ApiFailure(
                                            503,
                                            "Open Library is temporarily unavailable. Please retry"
                                                    + " later.",
                                            seconds,
                                            "HTTP_" + status);
                                }
                                // ISBN endpoints may redirect to an edition. Redirects never leave
                                // the configured
                                // origin.
                                if ((status == 301 || status == 302)
                                        && !redirected
                                        && uri.getPath().startsWith("/isbn/")) {
                                    URI location = response.getHeaders().getLocation();
                                    if (location == null) throw unavailable();
                                    URI target = uri.resolve(location);
                                    if (!target.getAuthority().equals(uri.getAuthority())
                                            || !target.getScheme().equals(uri.getScheme())
                                            || target.getQuery() != null
                                            || target.getFragment() != null
                                            || target.getUserInfo() != null
                                            || !target.getPath()
                                                    .matches("/books/OL[0-9]+M(\\.json)?"))
                                        throw unavailable();
                                    if (!target.getPath().endsWith(".json"))
                                        target = URI.create(target + ".json");
                                    return exchange(target, true);
                                }
                                if (status == 404)
                                    throw new ApiFailure(
                                            404, "No matching book metadata was found.");
                                if (status != 200)
                                    throw kz.shapshan.providers.ProviderDiagnostics.failure(
                                            "OPEN_LIBRARY", "HTTP_" + status, status);
                                if (response.getHeaders().getContentLength() > config.maxBytes())
                                    throw kz.shapshan.providers.ProviderDiagnostics.failure(
                                            "OPEN_LIBRARY", "OVERSIZED_PAYLOAD", 200);
                                byte[] bytes = response.getBody().readNBytes(config.maxBytes() + 1);
                                if (bytes.length > config.maxBytes())
                                    throw kz.shapshan.providers.ProviderDiagnostics.failure(
                                            "OPEN_LIBRARY", "OVERSIZED_PAYLOAD", 200);
                                JsonNode node = mapper.readTree(bytes);
                                if (node == null || !node.isObject())
                                    throw kz.shapshan.providers.ProviderDiagnostics.failure(
                                            "OPEN_LIBRARY", "MALFORMED_PAYLOAD", 200);
                                return node;
                            });
        } catch (ApiFailure ex) {
            throw ex;
        } catch (Exception ex) {
            throw kz.shapshan.providers.ProviderDiagnostics.failure(
                    "OPEN_LIBRARY", kz.shapshan.providers.ProviderDiagnostics.classify(ex), 0);
        }
    }

    private void pace() {
        gate.await("OPEN_LIBRARY", config.interval().toMillis());
    }

    public static long retrySeconds(String header) {
        if (header != null) {
            try {
                return Math.max(1, Long.parseLong(header));
            } catch (NumberFormatException ignored) {
                try {
                    return Math.max(
                            1,
                            Duration.between(
                                            Instant.now(),
                                            ZonedDateTime.parse(
                                                            header,
                                                            DateTimeFormatter.RFC_1123_DATE_TIME)
                                                    .toInstant())
                                    .toSeconds());
                } catch (RuntimeException invalid) {
                    /* Invalid headers use a conservative pause. */
                }
            }
        }
        return 30;
    }

    public URI uri(String path) {
        return config.baseUrl().resolve(path);
    }

    public static ApiFailure unavailable() {
        return new ApiFailure(
                502, "Open Library could not return usable metadata. Please try again.", 5);
    }
}
