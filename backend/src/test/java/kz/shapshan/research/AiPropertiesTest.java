package kz.shapshan.research;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.time.Duration;

class AiPropertiesTest {
    @Test
    void configurationDoesNotExposeKey() {
        assertThat(AiProperties.defaults(false, false, "synthetic-private-value").toString())
                .doesNotContain("synthetic-private-value")
                .contains("redacted");
    }

    @Test
    void alternateProviderModelAndExpandedBudgetsAreRejected() {
        assertThatThrownBy(
                        () ->
                                new AiProperties(
                                        true,
                                        true,
                                        "synthetic",
                                        "other",
                                        "openai/gpt-oss-20b",
                                        Duration.ofSeconds(3),
                                        Duration.ofSeconds(8),
                                        1000,
                                        65536))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () ->
                                new AiProperties(
                                        true,
                                        true,
                                        "synthetic",
                                        "groq",
                                        "unapproved-model",
                                        Duration.ofSeconds(3),
                                        Duration.ofSeconds(8),
                                        1000,
                                        65536))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () ->
                                new AiProperties(
                                        true,
                                        true,
                                        "synthetic",
                                        "groq",
                                        "openai/gpt-oss-20b",
                                        Duration.ofSeconds(3),
                                        Duration.ofSeconds(9),
                                        1000,
                                        65536))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
