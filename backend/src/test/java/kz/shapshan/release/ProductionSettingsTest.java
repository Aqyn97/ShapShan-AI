package kz.shapshan.release;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.*;

class ProductionSettingsTest {
    MockEnvironment valid() {
        var e = new MockEnvironment();
        e.setActiveProfiles("prod");
        return e.withProperty("release.public-origin", "https://demo.invalid")
                .withProperty("release.private-database-confirmed", "true")
                .withProperty(
                        "spring.datasource.url",
                        "jdbc:postgresql://db/release?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory")
                .withProperty("spring.datasource.username", "app")
                .withProperty("spring.datasource.password", "synthetic-local-test-password");
    }

    @Test
    void verifiedTlsAndDisabledAiAreAccepted() {
        assertThatCode(() -> ProductionSettings.validate(valid())).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "jdbc:postgresql://db/release",
                "jdbc:postgresql://db/release?sslmode=require",
                "jdbc:postgresql://db/release?sslmode=verify-full&sslfactory=org.postgresql.ssl.NonValidatingFactory",
                "jdbc:postgresql://db/release?sslmode=verify-full&sslmode=disable",
                "jdbc:postgresql://user:credential@db/release?sslmode=verify-full",
                "jdbc:postgresql://db/release?sslmode=verify-full&password=synthetic"
            })
    void insecureOrAmbiguousDatabaseSettingsFailClosed(String url) {
        assertThatThrownBy(
                        () ->
                                ProductionSettings.validate(
                                        valid().withProperty("spring.datasource.url", url)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining(url)
                .hasMessageNotContaining("synthetic-local-test-password");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "http://demo.invalid",
                "https://user@demo.invalid",
                "https://demo.invalid/path",
                "https://demo.invalid?x=1",
                "https://demo.invalid#x"
            })
    void unsafePublicOriginsAreRejected(String origin) {
        assertThatThrownBy(
                        () ->
                                ProductionSettings.validate(
                                        valid().withProperty("release.public-origin", origin)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void productionCannotEnableFixtureOrUnconfirmedInference() {
        var e = valid();
        e.setActiveProfiles("prod", "fixture");
        assertThatThrownBy(() -> ProductionSettings.validate(e))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(
                        () ->
                                ProductionSettings.validate(
                                        valid().withProperty("ai.enabled", "true")))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(
                        () ->
                                ProductionSettings.validate(
                                        valid().withProperty(
                                                        "release.private-database-confirmed",
                                                        "false")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void frontendHeadersAndSameOriginMutationBoundary() throws Exception {
        var filter = new ProductionWeb("https://demo.invalid");
        var request = new MockHttpServletRequest("GET", "/reports/example");
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> {});
        assertThat(response.getHeader("Content-Security-Policy"))
                .contains("script-src 'self'", "object-src 'none'")
                .doesNotContain("unsafe-inline", "unsafe-eval");
        assertThat(response.getHeader("Strict-Transport-Security")).contains("31536000");
        request = new MockHttpServletRequest("POST", "/api/v1/research");
        request.addHeader("Origin", "https://other.invalid");
        response = new MockHttpServletResponse();
        filter.doFilter(
                request,
                response,
                (req, res) -> {
                    throw new AssertionError("Foreign mutation reached the API");
                });
        assertThat(response.getStatus()).isEqualTo(403);
    }
}
