package kz.shapshan.providers;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ProviderDiagnosticsTest {
    @Test
    void transportCausesRemainDistinctWithoutRawMessages() {
        assertThat(ProviderDiagnostics.classify(new java.net.UnknownHostException("private query")))
                .isEqualTo("DNS");
        assertThat(
                        ProviderDiagnostics.classify(
                                new javax.net.ssl.SSLHandshakeException("private key")))
                .isEqualTo("TLS");
        assertThat(
                        ProviderDiagnostics.classify(
                                new java.net.http.HttpConnectTimeoutException("private")))
                .isEqualTo("CONNECT_TIMEOUT");
        assertThat(
                        ProviderDiagnostics.classify(
                                new RuntimeException(
                                        new java.net.SocketTimeoutException("private"))))
                .isEqualTo("RESPONSE_TIMEOUT");
        assertThat(ProviderDiagnostics.classify(new java.net.ConnectException("private")))
                .isEqualTo("CONNECTION");
        assertThat(ProviderDiagnostics.failure("MUSICBRAINZ", "HTTP_503", 503).publicMessage())
                .doesNotContain("private");
    }

    @Test
    void cacheBudgetIncludesAnEntryFloorAndNormalizedDataSize() {
        assertThat(CacheBudget.weight(java.util.Map.of("title", "small"), 32000)).isEqualTo(32000);
        assertThat(CacheBudget.weight("x".repeat(50000), 32000)).isGreaterThan(50000);
    }
}
