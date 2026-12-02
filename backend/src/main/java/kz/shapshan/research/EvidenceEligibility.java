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
        if (contentType.equals("MUSIC"))
            return facts.stream()
                    .filter(
                            f ->
                                    f.aiEligible()
                                            && f.category().equals("CONTEXT")
                                            && Set.of(
                                                            "MUSICBRAINZ_CORE_CC0_2026_12_02",
                                                            "CURATED_MUSIC_ORIGINAL_2026_12_02")
                                                    .contains(f.policy())
                                            && f.value() != null)
                    .sorted(
                            java.util.Comparator.comparing(
                                            (ResearchStore.Fact f) ->
                                                    !f.field().equals("musicIdentityContext"))
                                    .thenComparing(ResearchStore.Fact::field)
                                    .thenComparing(ResearchStore.Fact::id))
                    .limit(4)
                    .toList();
        return facts.stream()
                .filter(
                        f ->
                                f.aiEligible()
                                        && Set.of("CONTEXT", "CLASSIFICATION")
                                                .contains(f.category())
                                        && Set.of(
                                                        "WIKIDATA_CC0_2026_12_01",
                                                        "CURATED_ORIGINAL_2026_12_01")
                                                .contains(f.policy())
                                        && f.value() != null)
                .limit(20)
                .toList();
    }
}
