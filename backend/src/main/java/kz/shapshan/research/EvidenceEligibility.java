package kz.shapshan.research;

import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class EvidenceEligibility {
    public List<ResearchStore.Fact> forInference(List<ResearchStore.Fact> facts) {
        return forInference(facts, "BOOK");
    }

    public List<ResearchStore.Fact> forInference(
            List<ResearchStore.Fact> facts, String contentType) {
        boolean music = contentType.equals("MUSIC");
        var permitted =
                music
                        ? Set.of(
                                "MUSICBRAINZ_CORE_CC0_2026_12_02",
                                "CURATED_MUSIC_ORIGINAL_2026_12_02",
                                "EDITORIAL_CC0_ORIGINAL_2026_12_03")
                        : Set.of(
                                "WIKIDATA_CC0_2026_12_01",
                                "CURATED_ORIGINAL_2026_12_01",
                                "EDITORIAL_CC0_ORIGINAL_2026_12_03");
        var candidates =
                facts.stream()
                        .filter(
                                f ->
                                        f.aiEligible()
                                                && f.value() != null
                                                && permitted.contains(f.policy())
                                                && (music
                                                        ? f.category().equals("CONTEXT")
                                                        : Set.of("CONTEXT", "CLASSIFICATION")
                                                                .contains(f.category())))
                        .sorted(
                                Comparator.comparingInt(
                                                (ResearchStore.Fact f) ->
                                                        f.field().equals("editorial.overview")
                                                                ? 0
                                                                : f.field().startsWith("editorial.")
                                                                        ? 1
                                                                        : 2)
                                        .thenComparing(ResearchStore.Fact::field)
                                        .thenComparing(ResearchStore.Fact::id))
                        .toList();
        var selected = new ArrayList<ResearchStore.Fact>();
        int bytes = 0;
        var json = new tools.jackson.databind.json.JsonMapper();
        for (var fact : candidates) {
            // Budget complete, twice-encoded units (the user message is JSON inside JSON).
            // Keep the existing final 3500-byte provider guard; never truncate source values.
            int cost =
                    json.writeValueAsBytes(
                                            json.writeValueAsString(
                                                    Map.of(
                                                            "id",
                                                            fact.id(),
                                                            "field",
                                                            fact.field(),
                                                            "value",
                                                            fact.value(),
                                                            "category",
                                                            fact.category())))
                                    .length
                            + 1;
            if (bytes + cost > 2000) continue;
            selected.add(fact);
            bytes += cost;
            if (selected.size() == 4) break;
        }
        return List.copyOf(selected);
    }
}
