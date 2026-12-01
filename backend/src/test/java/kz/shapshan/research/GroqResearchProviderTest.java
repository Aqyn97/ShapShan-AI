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
                                "{\"choices\":[{\"message\":{\"content\":\"{\\\"evidenceIds\\\":[]}\"}}],\"usage\":{\"prompt_tokens\":100,\"completion_tokens\":10}}"));
        var output = provider.select(List.of());
        assertThat(output.inputTokens()).isEqualTo(100);
        assertThat(output.outputTokens()).isEqualTo(10);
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
}
