package kz.shapshan.music;

import static org.assertj.core.api.Assertions.*;

import kz.shapshan.shared.ApiFailure;

import okhttp3.mockwebserver.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;

import java.net.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

class MusicBrainzTest {
    MockWebServer server;
    MusicHttpClient client;
    MusicBrainz provider;
    static final String RECORDING = "11111111-1111-4111-8111-111111111111";

    @BeforeEach
    void start() throws Exception {
        server = new MockWebServer();
        server.start();
        var env = new MockEnvironment();
        env.setActiveProfiles("test");
        var p =
                new MusicProperties(
                        URI.create("http://127.0.0.1:" + server.getPort() + "/ws/2/"),
                        "Synthetic fixture",
                        Duration.ofMillis(20),
                        // Ordinary response/identity tests must tolerate cold CI HTTP startup.
                        // The dedicated timeout regression below keeps its own 250 ms bound.
                        Duration.ofSeconds(2),
                        1048576);
        client = new MusicHttpClient(p, env);
        provider = new MusicBrainz(client, p);
    }

    @AfterEach
    void stop() throws Exception {
        server.shutdown();
    }

    static String fixture(String name) throws Exception {
        try (var in = MusicBrainzTest.class.getResourceAsStream("/music/" + name + ".json")) {
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    void enqueue(String name) throws Exception {
        server.enqueue(
                new MockResponse()
                        .setHeader("Content-Type", "application/json")
                        .setBody(fixture(name)));
    }

    @Test
    void titleAndArtistAreEscapedAsQuotedLiteralTerms() throws Exception {
        enqueue("search");
        var q = new MusicQuery("A+B: \"hello\" / (live)", "Björk AND x:*", 2, 2);
        var result = provider.search(q);
        var req = server.takeRequest();
        String query = req.getRequestUrl().queryParameter("query");
        assertThat(query)
                .isEqualTo(q.lucene())
                .contains("\\+", "\\:", "\\\"", "artist:\"Björk AND x\\:\\*\"");
        assertThat(req.getRequestUrl().queryParameter("offset")).isEqualTo("2");
        assertThat(result.results()).hasSize(2);
        assertThat(result.results().getFirst().recordingId())
                .isNotEqualTo(result.results().getLast().recordingId());
    }

    @Test
    void recordingCompositionsAndCreditScopesAreSeparateAndBounded() throws Exception {
        enqueue("recording");
        enqueue("release1");
        enqueue("release2");
        var m = provider.resolve(RECORDING);
        assertThat(
                        m.artistCredits().getFirst().creditedName()
                                + m.artistCredits().getFirst().joinPhrase()
                                + m.artistCredits().getLast().creditedName())
                .isEqualTo("Fixture Artist feat. Featured Artist");
        assertThat(m.works()).hasSize(1);
        assertThat(m.works().getFirst().id()).isNotEqualTo(m.recordingId());
        assertThat(m.works().getFirst().performance().get("attributes"))
                .asList()
                .contains("instrumental");
        assertThat(m.releases().stream().map(MusicMetadata.Release::date))
                .containsExactly("2011", "2011-08");
        assertThat(m.credits())
                .anyMatch(
                        c ->
                                c.scope().equals("WORK")
                                        && c.role().equals("composer")
                                        && c.artistName().equals("Fixture Composer"));
        assertThat(m.credits())
                .anyMatch(
                        c ->
                                c.scope().equals("RELEASE")
                                        && c.artistName().equals("Album Producer"));
        assertThat(m.credits())
                .noneMatch(
                        c ->
                                c.scope().equals("RECORDING")
                                        && c.artistName().equals("Album Producer"));
        assertThat(new tools.jackson.databind.json.JsonMapper().writeValueAsString(m))
                .doesNotContain("RESTRICTED_", "1900");
        assertThat(server.getRequestCount()).isEqualTo(3);
        assertThat(server.takeRequest().getRequestUrl().queryParameter("inc"))
                .contains("work-level-rels")
                .doesNotContain("genres", "tags");
        assertThat(provider.resolve(RECORDING)).isEqualTo(m);
        assertThat(server.getRequestCount()).isEqualTo(3);
    }

    @Test
    void concurrentEquivalentSearchesCoalesce() throws Exception {
        enqueue("search");
        try (var pool = Executors.newFixedThreadPool(10)) {
            var list = new ArrayList<Future<MusicSearchResult>>();
            for (int i = 0; i < 20; i++)
                list.add(pool.submit(() -> provider.search(new MusicQuery("Fixture", "", 1, 2))));
            for (var f : list) assertThat(f.get(10, TimeUnit.SECONDS).results()).hasSize(2);
        }
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void missingOptionalFieldsRemainMissingAndEmptySearchIsDistinct() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"count\":0,\"recordings\":[]}"));
        assertThat(provider.search(new MusicQuery("none", "", 1, 10)).results()).isEmpty();
        server.enqueue(
                new MockResponse().setBody("{\"id\":\"" + RECORDING + "\",\"title\":\"Sparse\"}"));
        var m = provider.resolve(RECORDING);
        assertThat(m.durationMs()).isNull();
        assertThat(m.works()).isEmpty();
        assertThat(m.artistCredits()).isEmpty();
    }

    @Test
    void rateLimitPauseIsSharedAndDoesNotRetry() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(503).setHeader("Retry-After", "90"));
        assertThatThrownBy(() -> provider.search(new MusicQuery("one", "", 1, 1)))
                .isInstanceOfSatisfying(
                        ApiFailure.class, e -> assertThat(e.status()).isEqualTo(503));
        assertThatThrownBy(() -> provider.resolve(RECORDING)).isInstanceOf(ApiFailure.class);
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void redirectCannotChangeIdentityOrLeakIdentification() throws Exception {
        server.enqueue(
                new MockResponse()
                        .setResponseCode(301)
                        .setHeader("Location", "https://evil.invalid/recording/" + RECORDING));
        assertThatThrownBy(() -> provider.resolve(RECORDING))
                .isInstanceOfSatisfying(
                        ApiFailure.class, e -> assertThat(e.status()).isEqualTo(409));
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void differentReturnedIdentityIsNotSilentlyMerged() {
        server.enqueue(
                new MockResponse()
                        .setBody(
                                "{\"id\":\"22222222-2222-4222-8222-222222222222\",\"title\":\"Other\"}"));
        assertThatThrownBy(() -> provider.resolve(RECORDING))
                .isInstanceOfSatisfying(
                        ApiFailure.class, e -> assertThat(e.status()).isEqualTo(409));
    }

    @Test
    void timeoutIsBoundedAndNotRetried() {
        var env = new MockEnvironment();
        env.setActiveProfiles("test");
        var config =
                new MusicProperties(
                        URI.create("http://127.0.0.1:" + server.getPort() + "/ws/2/"),
                        "Synthetic fixture",
                        Duration.ofMillis(20),
                        Duration.ofMillis(250),
                        1048576);
        var bounded = new MusicBrainz(new MusicHttpClient(config, env), config);
        server.enqueue(
                new MockResponse()
                        .setHeadersDelay(1, TimeUnit.SECONDS)
                        .setBody("{\"count\":0,\"recordings\":[]}"));
        assertThatThrownBy(() -> bounded.search(new MusicQuery("slow", "", 1, 1)))
                .isInstanceOfSatisfying(
                        ApiFailure.class,
                        e -> {
                            assertThat(e.status()).isEqualTo(502);
                            assertThat(e.code()).isEqualTo("RESPONSE_TIMEOUT");
                        });
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"not-json", "[]", "{\"count\":1,\"recordings\":{}}"})
    void invalidResponsesAreNotCached(String body) {
        server.enqueue(new MockResponse().setBody(body));
        assertThatThrownBy(() -> provider.search(new MusicQuery("bad", "", 1, 1)))
                .isInstanceOf(ApiFailure.class);
    }

    @Test
    void oversizedResponseIsRejected() {
        server.enqueue(new MockResponse().setBody("x".repeat(1048577)));
        assertThatThrownBy(() -> provider.search(new MusicQuery("big", "", 1, 1)))
                .isInstanceOf(ApiFailure.class);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "http://evil.invalid/ws/2/recording",
                "file:///ws/2/recording",
                "https://musicbrainz.org@evil.invalid/ws/2/recording",
                "http://127.0.0.1:1/other",
                "https://musicbrainz.org/ws/2/../admin"
            })
    void arbitraryDestinationsAreRejected(String url) {
        assertThatThrownBy(() -> client.get(URI.create(url))).isInstanceOf(ApiFailure.class);
        assertThat(server.getRequestCount()).isZero();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "1-1-1-1-1",
                "../recording",
                "https://musicbrainz.org/recording/11111111-1111-4111-8111-111111111111",
                "not-a-uuid"
            })
    void invalidIdentifiersNeverReachProvider(String s) {
        assertThatThrownBy(() -> provider.resolve(s)).isInstanceOf(ApiFailure.class);
        assertThat(server.getRequestCount()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"2011", "2011-08", "2011-08-30"})
    void partialDatesRetainExactPrecision(String d) {
        assertThat(MusicQuery.date(d)).isEqualTo(d);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2011-00", "2011-02-30", "2011-08-01T00:00:00Z"})
    void invalidDatesAreNotInvented(String d) {
        assertThatThrownBy(() -> MusicQuery.date(d)).isInstanceOf(ApiFailure.class);
    }

    @Test
    void queryBoundsAndBlankInputAreEnforced() {
        assertThatThrownBy(() -> new MusicQuery("", "", 1, 10)).isInstanceOf(ApiFailure.class);
        assertThatThrownBy(() -> new MusicQuery("x".repeat(201), "", 1, 10))
                .isInstanceOf(ApiFailure.class);
        assertThatThrownBy(() -> new MusicQuery("x", "", 0, 10)).isInstanceOf(ApiFailure.class);
        assertThatThrownBy(() -> new MusicQuery("x", "", 1, 21)).isInstanceOf(ApiFailure.class);
        assertThat(new MusicQuery("", "Bjo\u0308rk", 1, 1).artist()).isEqualTo("Björk");
    }

    @ParameterizedTest
    @ValueSource(strings = {"relations", "releases"})
    void malformedOptionalCollectionsAreRejected(String field) {
        server.enqueue(
                new MockResponse()
                        .setBody(
                                "{\"id\":\""
                                        + RECORDING
                                        + "\",\"title\":\"Sparse\",\""
                                        + field
                                        + "\":{}}"));
        assertThatThrownBy(() -> provider.resolve(RECORDING)).isInstanceOf(ApiFailure.class);
    }

    @Test
    void waitingCallerRechecksPausePublishedByInflightResponse() throws Exception {
        var env = new MockEnvironment();
        env.setActiveProfiles("test");
        var limited =
                new MusicHttpClient(
                        new MusicProperties(
                                URI.create("http://127.0.0.1:" + server.getPort() + "/ws/2/"),
                                "Synthetic",
                                Duration.ofMillis(500),
                                Duration.ofSeconds(2),
                                1048576),
                        env);
        server.enqueue(
                new MockResponse()
                        .setResponseCode(503)
                        .setHeader("Retry-After", "90")
                        .setHeadersDelay(100, TimeUnit.MILLISECONDS));
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> limited.get(limited.uri("recording?query=one")));
            assertThat(server.takeRequest(2, TimeUnit.SECONDS)).isNotNull();
            var second = pool.submit(() -> limited.get(limited.uri("recording?query=two")));
            assertThatThrownBy(() -> first.get(3, TimeUnit.SECONDS))
                    .hasCauseInstanceOf(ApiFailure.class);
            assertThatThrownBy(() -> second.get(3, TimeUnit.SECONDS))
                    .hasCauseInstanceOf(ApiFailure.class);
        }
        assertThat(server.getRequestCount()).isEqualTo(1);
    }
}
