package kz.shapshan.research;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.*;

class ContextLibraryTest {
    static final JsonMapper JSON = new JsonMapper();

    @Test
    void inferenceBudgetOmitsWholeOversizedUnitsWithoutTruncatingOriginalFacts() {
        var oversized =
                new ResearchStore.Fact(
                        UUID.randomUUID(),
                        "editorial.overview",
                        Map.of("text", "é".repeat(2000)),
                        "https://www.wikidata.org/wiki/Q2320903",
                        "EDITORIAL_CC0_ORIGINAL_2026_12_03",
                        Instant.EPOCH,
                        "CONTEXT",
                        true);
        var small =
                new ResearchStore.Fact(
                        UUID.randomUUID(),
                        "editorial.author",
                        Map.of("text", "Original supported wording"),
                        oversized.url(),
                        oversized.policy(),
                        Instant.EPOCH,
                        "CONTEXT",
                        true);
        assertThat(new EvidenceEligibility().forInference(List.of(oversized, small), "BOOK"))
                .containsExactly(small);
        assertThat(((Map<?, ?>) oversized.value()).get("text")).isEqualTo("é".repeat(2000));
    }

    tools.jackson.databind.JsonNode library() throws Exception {
        try (var in = getClass().getResourceAsStream("/research/context-library.json")) {
            return JSON.readTree(in.readAllBytes());
        }
    }

    @Test
    void actualReviewedCoverageHasExactIdentitiesAndNoHumanApprovalClaim() throws Exception {
        var entries = ContextLibrary.validate(library());
        assertThat(entries.keySet().stream().filter(k -> k.startsWith("BOOK:"))).hasSize(10);
        assertThat(entries.keySet().stream().filter(k -> k.startsWith("MUSIC:"))).hasSize(2);
        assertThat(entries)
                .containsKeys("BOOK:OL45804W", "MUSIC:e83bc6ba-eff9-412c-8c11-5153672f25e7");
        assertThat(JSON.writeValueAsString(entries)).contains("independent human review pending");
    }

    @Test
    void unsafeSourcesAndUnreviewedUnitsAreRejected() throws Exception {
        var root = JSON.createArrayNode();
        var item = library().get(0).deepCopy();
        ((tools.jackson.databind.node.ObjectNode) item).put("sourceUrl", "https://evil.invalid");
        root.add(item);
        assertThatThrownBy(() -> ContextLibrary.validate(root))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rendererPreservesOriginalTextAndRejectsUnsupportedOrForeignPolicyUnits() throws Exception {
        var value = JSON.readValue(library().get(0).path("units").get(0).toString(), Map.class);
        var fact =
                new ResearchStore.Fact(
                        UUID.randomUUID(),
                        "editorial.overview",
                        value,
                        "https://www.wikidata.org/wiki/Q2320903",
                        "EDITORIAL_CC0_ORIGINAL_2026_12_03",
                        Instant.EPOCH,
                        "CONTEXT",
                        true);
        var r =
                new ResearchStore.Report(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Title",
                        1,
                        "FACTS_ONLY",
                        Instant.EPOCH,
                        "",
                        List.of(fact),
                        "BOOK");
        assertThat(UnderstandingRenderer.render(r).quickUnderstanding().getFirst().text())
                .isEqualTo(value.get("text"));
        var wrong =
                new ResearchStore.Fact(
                        fact.id(),
                        fact.field(),
                        fact.value(),
                        fact.url(),
                        "UNREVIEWED",
                        Instant.EPOCH,
                        "CONTEXT",
                        true);
        var rejected =
                new ResearchStore.Report(
                        r.id(),
                        r.contentId(),
                        r.title(),
                        1,
                        r.generationMode(),
                        r.createdAt(),
                        "",
                        List.of(wrong),
                        "BOOK");
        assertThat(UnderstandingRenderer.render(rejected).quickUnderstanding()).isEmpty();
        assertThat(UnderstandingRenderer.render(rejected).missingInformation()).isNotEmpty();
    }
}
