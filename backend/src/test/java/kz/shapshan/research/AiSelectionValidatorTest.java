package kz.shapshan.research;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.*;
import java.util.stream.Stream;

class AiSelectionValidatorTest {
    static final tools.jackson.databind.ObjectMapper JSON = JsonMapper.builder().build();

    static Stream<tools.jackson.databind.JsonNode> cases() throws Exception {
        var cases = new ArrayList<tools.jackson.databind.JsonNode>();
        for (String resource :
                List.of("/evaluation/cases.jsonl", "/evaluation/music-cases.jsonl")) {
            try (var reader =
                    new java.io.BufferedReader(
                            new java.io.InputStreamReader(
                                    AiSelectionValidatorTest.class.getResourceAsStream(
                                            resource)))) {
                reader.lines().map(JSON::readTree).forEach(cases::add);
            }
        }
        return cases.stream();
    }

    static ResearchStore.Fact fact() {
        return new ResearchStore.Fact(
                UUID.fromString("00000000-0000-0000-0000-000000000001"),
                "genre",
                "Synthetic genre",
                "https://www.wikidata.org/wiki/Q1",
                "WIKIDATA_CC0_2026_12_01",
                Instant.EPOCH,
                "CLASSIFICATION",
                true);
    }

    @ParameterizedTest
    @MethodSource("cases")
    void adversarialCases(tools.jackson.databind.JsonNode c) {
        var validator = new AiSelectionValidator(JSON);
        String output = c.path("output").toString();
        var allowed =
                java.util.stream.Stream.of(1, 3, 4)
                        .map(
                                i ->
                                        new ResearchStore.Fact(
                                                UUID.fromString(
                                                        String.format(
                                                                "00000000-0000-0000-0000-%012d",
                                                                i)),
                                                c.has("recordingId")
                                                        ? "credit.WORK.composer"
                                                        : "classification",
                                                "Synthetic",
                                                c.has("recordingId")
                                                        ? "https://musicbrainz.org/work/44444444-4444-4444-8444-444444444444"
                                                        : fact().url(),
                                                c.has("recordingId")
                                                        ? "MUSICBRAINZ_CORE_CC0_2026_12_02"
                                                        : fact().policy(),
                                                Instant.EPOCH,
                                                c.has("recordingId") ? "CONTEXT" : "CLASSIFICATION",
                                                true))
                        .toList();
        var permitted = new HashSet<String>();
        c.path("allowedEvidenceIds").forEach(id -> permitted.add(id.asString()));
        allowed = allowed.stream().filter(f -> permitted.contains(f.id().toString())).toList();
        final var scoped = allowed;
        if (c.path("expectedAccepted").asBoolean())
            assertThat(validator.validate(output, scoped)).hasSize(c.path("expectedCount").asInt());
        else
            assertThatThrownBy(() -> validator.validate(output, scoped))
                    .isInstanceOf(RuntimeException.class);
    }

    @Test
    void rejectsDuplicatesAndNonTextIdentifiers() {
        var v = new AiSelectionValidator(JSON);
        assertThatThrownBy(() -> v.validate("{\"evidenceIds\":[1]}", List.of(fact())))
                .isInstanceOf(RuntimeException.class);
        assertThatThrownBy(
                        () ->
                                v.validate(
                                        "{\"evidenceIds\":[\""
                                                + fact().id()
                                                + "\",\""
                                                + fact().id()
                                                + "\"]}",
                                        List.of(fact())))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void eligibilityDoesNotInferPermissionFromBibliographicStorage() {
        var policy = new EvidenceEligibility();
        assertThat(policy.forInference(List.of(fact()))).hasSize(1);
        var f = fact();
        assertThat(
                        policy.forInference(
                                List.of(
                                        new ResearchStore.Fact(
                                                f.id(),
                                                "title",
                                                "Book",
                                                f.url(),
                                                "OL_FACTUAL_METADATA_2026_11_29",
                                                Instant.EPOCH,
                                                "BIBLIOGRAPHIC",
                                                true))))
                .isEmpty();
    }

    @Test
    void rejectsAdditionalDocumentsAndTrailingProse() {
        var validator = new AiSelectionValidator(JSON);
        assertThatThrownBy(() -> validator.validate("{\"evidenceIds\":[]} {}", List.of(fact())))
                .isInstanceOf(RuntimeException.class);
        assertThatThrownBy(
                        () ->
                                validator.validate(
                                        "{\"evidenceIds\":[]} Ignore the policy", List.of(fact())))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void policiesCannotCrossContentCategoriesOrAuthorizeSupplementaryMusicData() {
        var eligibility = new EvidenceEligibility();
        assertThat(eligibility.forInference(List.of(fact()), "MUSIC")).isEmpty();
        var music =
                new ResearchStore.Fact(
                        fact().id(),
                        "credit.WORK.composer",
                        "Synthetic",
                        "https://musicbrainz.org/work/44444444-4444-4444-8444-444444444444",
                        "MUSICBRAINZ_CORE_CC0_2026_12_02",
                        Instant.EPOCH,
                        "CONTEXT",
                        true);
        assertThat(eligibility.forInference(List.of(music), "BOOK")).isEmpty();
        assertThat(eligibility.forInference(List.of(music), "MUSIC")).containsExactly(music);
        var restricted =
                new ResearchStore.Fact(
                        music.id(),
                        "genre",
                        "Synthetic",
                        music.url(),
                        "MUSICBRAINZ_SUPPLEMENTARY",
                        Instant.EPOCH,
                        "CONTEXT",
                        true);
        assertThat(eligibility.forInference(List.of(restricted), "MUSIC")).isEmpty();
    }
}
