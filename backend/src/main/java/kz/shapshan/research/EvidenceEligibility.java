package kz.shapshan.research;

import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class EvidenceEligibility {
    public List<ResearchStore.Fact> forInference(List<ResearchStore.Fact> facts) {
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
