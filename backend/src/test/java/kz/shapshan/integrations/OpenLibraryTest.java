package kz.shapshan.integrations;

import static org.assertj.core.api.Assertions.*;

import kz.shapshan.configuration.ProviderProperties;
import kz.shapshan.search.*;
import kz.shapshan.shared.ApiFailure;

import okhttp3.mockwebserver.*;

import org.junit.jupiter.api.*;
import org.springframework.mock.env.MockEnvironment;

import java.net.URI;
import java.time.*;
import java.util.concurrent.*;

class OpenLibraryTest {
    MockWebServer server;
    OpenLibraryClient client;
    OpenLibrary provider;

    @BeforeEach
    void setup() throws Exception {
        server = new MockWebServer();
        server.start();
        client = client(Duration.ofMillis(10), Duration.ofMillis(250));
        provider = new OpenLibrary(client);
    }

    OpenLibraryClient client(Duration interval, Duration timeout) {
        var environment = new MockEnvironment();
        environment.setActiveProfiles("test");
        return new OpenLibraryClient(
                new ProviderProperties(
                        URI.create("http://127.0.0.1:" + server.getPort()),
                        "ShapShan-test",
                        interval,
                        timeout,
                        2048),
                environment);
    }

    @AfterEach
    void stop() throws Exception {
        server.shutdown();
    }

    void json(String body) {
        server.enqueue(
                new MockResponse().setHeader("Content-Type", "application/json").setBody(body));
    }

    SearchRequest request() {
        return new SearchRequest(SearchRequest.Mode.TITLE, "Test & 世界", "A B", 1, 20);
    }

    @Test
    void mapsMultipleWorksAndMissingFieldsAndCachesNormalizedRequest() throws Exception {
        json(
                """
                {"numFound":2,"docs":[{"key":"/works/OL1W","title":"One","author_name":["A","B"],"edition_count":3,"first_publish_year":1950},{"key":"OL2W","title":"Two"}]}
                """);
        var r = provider.search(request());
        assertThat(r.results()).hasSize(2);
        assertThat(r.results().getFirst().authors()).containsExactly("A", "B");
        assertThat(r.results().get(1).firstPublishYear()).isNull();
        assertThat(r.results().get(1).authors()).isEmpty();
        assertThat(
                        provider.search(
                                new SearchRequest(
                                        SearchRequest.Mode.TITLE, "  Test  & 世界 ", "A  B", 1, 20)))
                .isEqualTo(r);
        assertThat(server.getRequestCount()).isEqualTo(1);
        var http = server.takeRequest();
        assertThat(http.getHeader("User-Agent")).isEqualTo("ShapShan-test");
        assertThat(http.getRequestUrl().queryParameter("title")).isEqualTo("Test & 世界");
        assertThat(http.getRequestUrl().queryParameter("author")).isEqualTo("A B");
    }

    @Test
    void emptyResultsAreSuccessfulAndCached() {
        json("{\"numFound\":0,\"docs\":[]}");
        assertThat(provider.search(request()).results()).isEmpty();
        provider.search(request());
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void authorSearchUsesAuthorFieldAndPagination() throws Exception {
        json("{\"numFound\":0,\"docs\":[]}");
        provider.search(new SearchRequest(SearchRequest.Mode.AUTHOR, "Le Guin", null, 2, 40));
        var url = server.takeRequest().getRequestUrl();
        assertThat(url.queryParameter("author")).isEqualTo("Le Guin");
        assertThat(url.queryParameter("page")).isEqualTo("2");
        assertThat(url.queryParameter("limit")).isEqualTo("40");
    }

    @Test
    void malformedJsonIsNotCached() {
        json("invalid");
        assertThatThrownBy(() -> provider.search(request())).isInstanceOf(ApiFailure.class);
        json("{\"numFound\":0,\"docs\":[]}");
        provider.search(request());
        assertThat(server.getRequestCount()).isEqualTo(2);
    }

    @Test
    void rejectsMalformedSearchShape() {
        json("{\"docs\":{}}");
        assertThatThrownBy(() -> provider.search(request())).isInstanceOf(ApiFailure.class);
    }

    @Test
    void respects429BackoffWithoutRetryLoop() {
        server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "10"));
        assertThatThrownBy(() -> provider.search(request()))
                .isInstanceOfSatisfying(
                        ApiFailure.class,
                        e -> {
                            assertThat(e.status()).isEqualTo(503);
                            assertThat(e.retryAfter()).isEqualTo(10);
                        });
        assertThatThrownBy(() -> provider.search(request())).isInstanceOf(ApiFailure.class);
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void serverErrorsAreUnavailableNotEmpty() {
        server.enqueue(new MockResponse().setResponseCode(500));
        assertThatThrownBy(() -> provider.search(request()))
                .isInstanceOfSatisfying(
                        ApiFailure.class, e -> assertThat(e.status()).isEqualTo(502));
    }

    @Test
    void timeoutIsBounded() {
        server.enqueue(new MockResponse().setBody("{}").setHeadersDelay(2, TimeUnit.SECONDS));
        long start = System.nanoTime();
        assertThatThrownBy(() -> provider.search(request())).isInstanceOf(ApiFailure.class);
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(2));
    }

    @Test
    void bodyReadTimeoutIsBounded() {
        server.enqueue(new MockResponse().setBody("{\"x\":1}").setBodyDelay(2, TimeUnit.SECONDS));
        long start = System.nanoTime();
        assertThatThrownBy(() -> client.get(client.uri("/search.json")))
                .isInstanceOf(ApiFailure.class);
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(1));
    }

    @Test
    void responseSizeIsBounded() {
        json("{\"x\":\"" + "x".repeat(3000) + "\"}");
        assertThatThrownBy(() -> provider.search(request())).isInstanceOf(ApiFailure.class);
    }

    @Test
    void preventsArbitraryHostsAndRedirects() {
        assertThatThrownBy(() -> client.get(URI.create("http://evil.test/search.json")))
                .isInstanceOf(ApiFailure.class);
        server.enqueue(
                new MockResponse()
                        .setResponseCode(302)
                        .setHeader("Location", "http://evil.test/books/OL1M"));
        assertThatThrownBy(
                        () ->
                                provider.search(
                                        new SearchRequest(
                                                SearchRequest.Mode.ISBN,
                                                "0306406152",
                                                null,
                                                1,
                                                20)))
                .isInstanceOf(ApiFailure.class);
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void liveRequestsFailClosedUntilOperatorContactIsConfigured() {
        var unconfigured =
                new OpenLibraryClient(
                        new ProviderProperties(
                                URI.create("https://openlibrary.org"),
                                "ShapShanAI/0.1",
                                Duration.ofSeconds(1),
                                Duration.ofSeconds(1),
                                2048),
                        new MockEnvironment());
        assertThatThrownBy(() -> unconfigured.get(unconfigured.uri("/search.json")))
                .isInstanceOfSatisfying(
                        ApiFailure.class, e -> assertThat(e.status()).isEqualTo(503));
    }

    @Test
    void validatesConfiguredDestinationEvenInTestMode() {
        assertThatThrownBy(
                        () ->
                                new OpenLibraryClient(
                                        new ProviderProperties(
                                                URI.create("http://evil.test"),
                                                "test",
                                                Duration.ofSeconds(1),
                                                Duration.ofSeconds(1),
                                                2048),
                                        new MockEnvironment()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void serializesProviderWideRateLimit() {
        var paced = client(Duration.ofMillis(100), Duration.ofSeconds(1));
        json("{}");
        json("{}");
        json("{}");
        long start = System.nanoTime();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var tasks =
                    java.util.stream.IntStream.range(0, 3)
                            .mapToObj(
                                    i ->
                                            executor.submit(
                                                    () -> paced.get(paced.uri("/search.json"))))
                            .toList();
            tasks.forEach(
                    f -> {
                        try {
                            f.get();
                        } catch (Exception e) {
                            throw new AssertionError(e);
                        }
                    });
        }
        assertThat(Duration.ofNanos(System.nanoTime() - start).toMillis())
                .isGreaterThanOrEqualTo(180);
        assertThat(server.getRequestCount()).isEqualTo(3);
    }

    @Test
    void coalescesConcurrentIdenticalSearches() {
        json("{\"numFound\":0,\"docs\":[]}");
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var tasks =
                    java.util.stream.IntStream.range(0, 8)
                            .mapToObj(i -> executor.submit(() -> provider.search(request())))
                            .toList();
            tasks.forEach(
                    f -> {
                        try {
                            assertThat(f.get().results()).isEmpty();
                        } catch (Exception e) {
                            throw new AssertionError(e);
                        }
                    });
        }
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void resolvesWorkAuthorAndEditionWithIsbnEquivalence() {
        json(
                "{\"key\":\"/works/OL1W\",\"title\":\"One\",\"authors\":[{\"author\":{\"key\":\"/authors/OL2A\"}}]}");
        json("{\"key\":\"/authors/OL2A\",\"name\":\"A\"}");
        json(
                "{\"key\":\"/books/OL3M\",\"title\":\"Uno\",\"works\":[{\"key\":\"/works/OL1W\"}],\"isbn_10\":[\"0306406152\"],\"isbn_13\":[\"9780306406157\",\"broken\"],\"languages\":[{\"key\":\"/languages/spa\"}]}");
        var m = provider.resolve("OL1W", "OL3M");
        assertThat(m.authors().getFirst().name()).isEqualTo("A");
        assertThat(m.edition().isbn13()).containsExactly("9780306406157");
        assertThat(m.edition().languages()).containsExactly("spa");
        assertThat(m.firstPublication()).isNull();
        assertThat(m.edition().publicationDate()).isNull();
        assertThat(provider.resolve("OL1W", "OL3M")).isEqualTo(m);
        assertThat(server.getRequestCount()).isEqualTo(3);
    }

    @Test
    void rejectsUnrelatedEditionAndIdentityMismatch() {
        json("{\"key\":\"/works/OL1W\",\"title\":\"One\"}");
        json("{\"key\":\"/books/OL3M\",\"title\":\"Two\",\"works\":[{\"key\":\"/works/OL2W\"}]}");
        assertThatThrownBy(() -> provider.resolve("OL1W", "OL3M"))
                .isInstanceOfSatisfying(
                        ApiFailure.class, e -> assertThat(e.status()).isEqualTo(409));
        json("{\"key\":\"/works/OL5W\",\"title\":\"Wrong\"}");
        assertThatThrownBy(() -> provider.resolve("OL1W", null)).isInstanceOf(ApiFailure.class);
    }

    @Test
    void followsSameOriginIsbnEditionRedirect() {
        server.enqueue(
                new MockResponse().setResponseCode(302).setHeader("Location", "/books/OL3M"));
        json(
                "{\"key\":\"/books/OL3M\",\"title\":\"Edition\",\"works\":[{\"key\":\"/works/OL1W\"}]}");
        var r =
                provider.search(
                        new SearchRequest(SearchRequest.Mode.ISBN, "0306406152", null, 1, 20));
        assertThat(r.results().getFirst().editionId()).isEqualTo("OL3M");
    }

    @Test
    void isbnNotFoundIsEmpty() {
        server.enqueue(new MockResponse().setResponseCode(404));
        assertThat(
                        provider.search(
                                        new SearchRequest(
                                                SearchRequest.Mode.ISBN, "0306406152", null, 1, 20))
                                .results())
                .isEmpty();
    }

    @Test
    void parsesRetryAfterFormats() {
        assertThat(OpenLibraryClient.retrySeconds("bad")).isEqualTo(30);
        assertThat(OpenLibraryClient.retrySeconds("-1")).isEqualTo(1);
        assertThat(OpenLibraryClient.retrySeconds("999999")).isEqualTo(999999);
        assertThat(
                        OpenLibraryClient.retrySeconds(
                                java.time.ZonedDateTime.now(java.time.ZoneOffset.UTC)
                                        .plusSeconds(60)
                                        .format(
                                                java.time.format.DateTimeFormatter
                                                        .RFC_1123_DATE_TIME)))
                .isBetween(58L, 60L);
    }
}
