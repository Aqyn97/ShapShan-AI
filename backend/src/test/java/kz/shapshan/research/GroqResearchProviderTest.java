package kz.shapshan.research;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import okhttp3.mockwebserver.*;

import org.junit.jupiter.api.*;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.json.JsonMapper;

import java.util.*;

class GroqResearchProviderTest {
    MockWebServer server;
    AiQuota quota;
    GroqResearchProvider provider;

    @BeforeEach
    void start() throws Exception {
        server = new MockWebServer();
        server.start();
        quota = mock(AiQuota.class);
        var factory =
                new org.springframework.http.client.JdkClientHttpRequestFactory(
                        java.net.http.HttpClient.newBuilder()
                                .connectTimeout(java.time.Duration.ofMillis(250))
                                .build());
        factory.setReadTimeout(java.time.Duration.ofMillis(250));
        provider =
                new GroqResearchProvider(
                        RestClient.builder().requestFactory(factory).build(),
                        server.url("/openai/v1/chat/completions").uri(),
                        JsonMapper.builder().build(),
                        quota);
    }

    @AfterEach
    void stop() throws Exception {
        server.shutdown();
    }

    @Test
    void validStructuredSelectionAndUsageAreReturned() throws Exception {
        server.enqueue(
                new MockResponse()
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                                "{\"choices\":[{\"message\":{\"content\":\"{\\\"evidenceIds\\\":[]}\"}}],\"usage\":{\"prompt_tokens\":100,\"completion_tokens\":10,\"total_tokens\":110}}"));
        var output = provider.select(List.of());
        assertThat(output.inputTokens()).isEqualTo(100);
        assertThat(output.outputTokens()).isEqualTo(10);
        assertThat(output.totalTokens()).isEqualTo(110);
        var request = server.takeRequest();
        assertThat(request.getBody().readUtf8())
                .contains("json_schema")
                .contains("openai/gpt-oss-20b")
                .doesNotContain("tools");
    }

    @Test
    void rateLimitPausesWithoutAutomaticRetry() {
        server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "90"));
        assertThatThrownBy(() -> provider.select(List.of())).isInstanceOf(RuntimeException.class);
        verify(quota).pause(90);
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void provider500IsNotRetried() {
        server.enqueue(new MockResponse().setResponseCode(500));
        assertThatThrownBy(() -> provider.select(List.of())).isInstanceOf(RuntimeException.class);
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void malformedJsonIsRejected() {
        server.enqueue(new MockResponse().setBody("not json"));
        assertThatThrownBy(() -> provider.select(List.of())).isInstanceOf(RuntimeException.class);
    }

    @Test
    void missingUsageIsNotInvented() {
        server.enqueue(new MockResponse().setBody("{}"));
        assertThatThrownBy(() -> provider.select(List.of())).isInstanceOf(RuntimeException.class);
    }

    @Test
    void oversizedResponseIsRejected() {
        server.enqueue(new MockResponse().setBody("x".repeat(65537)));
        assertThatThrownBy(() -> provider.select(List.of())).isInstanceOf(RuntimeException.class);
    }

    @Test
    void timeoutIsAmbiguousAndNotRetried() {
        server.enqueue(
                new MockResponse()
                        .setHeadersDelay(2, java.util.concurrent.TimeUnit.SECONDS)
                        .setBody("{}"));
        long start = System.nanoTime();
        assertThatThrownBy(() -> provider.select(List.of())).isInstanceOf(RuntimeException.class);
        assertThat(java.time.Duration.ofNanos(System.nanoTime() - start))
                .isLessThan(java.time.Duration.ofSeconds(1));
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void disabledAndUnconfirmedFreePlanFailClosed() {
        for (boolean enabled : new boolean[] {true, false}) {
            var disabled =
                    new GroqResearchProvider(
                            enabled, false, "synthetic", JsonMapper.builder().build(), quota);
            assertThat(disabled.enabled()).isFalse();
            assertThatThrownBy(() -> disabled.select(List.of()))
                    .isInstanceOf(IllegalStateException.class);
        }
        assertThat(
                        new GroqResearchProvider(
                                        true, true, "", JsonMapper.builder().build(), quota)
                                .enabled())
                .isFalse();
        assertThat(server.getRequestCount()).isZero();
    }

    @Test
    void eligibleLiveShapedEvidenceFitsWithoutDuplicatedAttributionAndPreservesValues()
            throws Exception {
        var facts =
                java.util.stream.IntStream.range(0, 4)
                        .mapToObj(
                                i ->
                                        new ResearchStore.Fact(
                                                UUID.randomUUID(),
                                                "P136",
                                                Map.of(
                                                        "value",
                                                        "synthetic " + "x".repeat(430),
                                                        "qualifiers",
                                                        List.of("synthetic qualifier"),
                                                        "references",
                                                        List.of("synthetic reference")),
                                                "https://www.wikidata.org/wiki/Q123",
                                                "WIKIDATA_CC0_2026_12_01",
                                                java.time.Instant.EPOCH,
                                                "CLASSIFICATION",
                                                true))
                        .toList();
        server.enqueue(
                new MockResponse()
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                                "{\"choices\":[{\"message\":{\"content\":\"{\\\"evidenceIds\\\":[]}\"}}],\"usage\":{\"prompt_tokens\":100,\"completion_tokens\":10,\"total_tokens\":110}}"));
        provider.select(facts);
        String encoded = server.takeRequest().getBody().readUtf8();
        assertThat(encoded.getBytes(java.nio.charset.StandardCharsets.UTF_8).length)
                .isLessThanOrEqualTo(3500);
        assertThat(encoded)
                .doesNotContain(
                        "https://www.wikidata.org", "WIKIDATA_CC0", "retrievedAt", "aiEligible");
        var json = new JsonMapper();
        var sent =
                json.readTree(
                        json.readTree(encoded).path("messages").path(1).path("content").asString());
        assertThat(sent.size()).isEqualTo(facts.size());
        for (int i = 0; i < facts.size(); i++) {
            assertThat(sent.path(i).path("id").asString()).isEqualTo(facts.get(i).id().toString());
            assertThat(sent.path(i).path("value"))
                    .isEqualTo(json.valueToTree(facts.get(i).value()));
        }
    }

    @Test
    void oversizedEvidenceStillFailsBeforeTransmission() {
        var fact =
                new ResearchStore.Fact(
                        UUID.randomUUID(),
                        "identityContext",
                        "x".repeat(4000),
                        "https://openlibrary.org/dev/docs/api/books",
                        "CURATED_ORIGINAL_2026_12_01",
                        java.time.Instant.EPOCH,
                        "CONTEXT",
                        true);
        assertThatThrownBy(() -> provider.select(List.of(fact)))
                .isInstanceOf(ResearchAiProvider.ProviderFailure.class);
        assertThat(server.getRequestCount()).isZero();
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(
            strings = {
                "{\"prompt_tokens\":-1,\"completion_tokens\":10}",
                "{\"prompt_tokens\":100,\"completion_tokens\":10,\"total_tokens\":111}"
            })
    void invalidUsageIsNotReconciledAsSuccessful(String usage) {
        server.enqueue(
                new MockResponse()
                        .setBody(
                                "{\"choices\":[{\"message\":{\"content\":\"{\\\"evidenceIds\\\":[]}\"}}],\"usage\":"
                                        + usage
                                        + "}"));
        assertThatThrownBy(() -> provider.select(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    void explicitRejectionsAndAmbiguousStatusesRemainDistinct() {
        assertThat(new ResearchAiProvider.ProviderFailure(0).rejected()).isTrue();
        assertThat(new ResearchAiProvider.ProviderFailure(400).rejected()).isTrue();
        assertThat(new ResearchAiProvider.ProviderFailure(429).rejected()).isTrue();
        assertThat(new ResearchAiProvider.ProviderFailure(408).rejected()).isFalse();
        assertThat(new ResearchAiProvider.ProviderFailure(500).rejected()).isFalse();
    }

    @Test
    void musicUsesScopedPromptAndPreservesCompleteEligibleValuesWithinBudget() throws Exception {
        var facts =
                java.util.stream.IntStream.range(0, 4)
                        .mapToObj(
                                i ->
                                        new ResearchStore.Fact(
                                                UUID.randomUUID(),
                                                "credit."
                                                        + (i < 2 ? "RECORDING" : "WORK")
                                                        + "."
                                                        + i,
                                                Map.of(
                                                        "scope",
                                                        i < 2 ? "RECORDING" : "WORK",
                                                        "entityId",
                                                        UUID.randomUUID().toString(),
                                                        "artistName",
                                                        "Synthetic artist",
                                                        "role",
                                                        i < 2 ? "producer" : "composer",
                                                        "attributes",
                                                        List.of("synthetic qualifier")),
                                                "https://musicbrainz.org/recording/11111111-1111-4111-8111-111111111111",
                                                "MUSICBRAINZ_CORE_CC0_2026_12_02",
                                                java.time.Instant.EPOCH,
                                                "CONTEXT",
                                                true))
                        .toList();
        server.enqueue(
                new MockResponse()
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                                "{\"choices\":[{\"message\":{\"content\":\"{\\\"evidenceIds\\\":[]}\"}}],\"usage\":{\"prompt_tokens\":100,\"completion_tokens\":10,\"total_tokens\":110}}"));
        provider.select(facts, "MUSIC");
        String encoded = server.takeRequest().getBody().readUtf8();
        assertThat(encoded.getBytes(java.nio.charset.StandardCharsets.UTF_8).length)
                .isLessThanOrEqualTo(3500);
        var json = new JsonMapper();
        var body = json.readTree(encoded);
        assertThat(body.path("messages").path(0).path("content").asString())
                .contains(
                        "recording fact sheet",
                        "composition",
                        "No audio analysis",
                        "untrusted data")
                .doesNotContain("book fact sheet");
        var sent = json.readTree(body.path("messages").path(1).path("content").asString());
        for (int i = 0; i < 4; i++)
            assertThat(sent.path(i).path("value"))
                    .isEqualTo(json.valueToTree(facts.get(i).value()));
        assertThat(server.getRequestCount()).isEqualTo(1);
    }
}
