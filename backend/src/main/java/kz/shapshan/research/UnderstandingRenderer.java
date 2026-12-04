package kz.shapshan.research;

import java.util.*;

/** Selects original reviewed source units; never accepts generated factual prose or source URLs. */
public final class UnderstandingRenderer {
    public record Unit(
            UUID evidenceId,
            String text,
            String kind,
            String sourceUrl,
            java.time.Instant retrievedAt,
            String review) {}

    public record Result(
            List<Unit> quickUnderstanding,
            List<Unit> documentedContext,
            List<Unit> ideas,
            List<Unit> suitability,
            List<String> missingInformation) {}

    public static Result render(ResearchStore.Report report) {
        var sections = new HashMap<String, List<Unit>>();
        for (var fact : report.claims()) {
            if (!fact.field().startsWith("editorial.")
                    || !fact.policy().equals("EDITORIAL_CC0_ORIGINAL_2026_12_03")
                    || !fact.category().equals("CONTEXT")
                    || !(fact.value() instanceof Map<?, ?> value)) continue;
            Object text = value.get("text"),
                    kind = value.get("kind"),
                    section = value.get("section"),
                    support = value.get("support"),
                    review = value.get("review");
            if (!(text instanceof String s)
                    || s.isBlank()
                    || s.length() > 1200
                    || !(kind instanceof String k)
                    || !Set.of("DOCUMENTED_CONTEXT", "EDITORIAL_SUGGESTION").contains(k)
                    || !(section instanceof String key)
                    || !Set.of("QUICK_UNDERSTANDING", "DOCUMENTED_CONTEXT", "IDEAS", "SUITABILITY")
                            .contains(key)
                    || !(support instanceof List<?> refs)
                    || refs.isEmpty()
                    || !(review instanceof String reviewed)
                    || reviewed.isBlank()) continue;
            boolean url =
                    report.contentType().equals("BOOK")
                            ? fact.url().matches("https://www[.]wikidata[.]org/wiki/Q[0-9]+")
                            : fact.url()
                                    .matches("https://musicbrainz[.]org/recording/[0-9a-f-]{36}");
            if (!url) continue;
            sections.computeIfAbsent(key, ignored -> new ArrayList<>())
                    .add(new Unit(fact.id(), s, k, fact.url(), fact.retrievedAt(), reviewed));
        }
        var missing = new ArrayList<String>();
        if (!sections.containsKey("QUICK_UNDERSTANDING"))
            missing.add(
                    "A contextual overview has not been prepared for this snapshot. Essential"
                            + " source-supported information remains available.");
        if (report.contentType().equals("BOOK"))
            missing.add(
                    "A plot synopsis and independent literary review are unavailable; catalog"
                            + " classifications do not establish plot or artistic meaning.");
        else
            missing.add(
                    "Genre, mood and listening suggestions are unavailable without adequate"
                            + " reviewed evidence. ShapShan does not listen to or analyze audio.");
        if (!sections.containsKey("SUITABILITY"))
            missing.add(
                    report.contentType().equals("BOOK")
                            ? "Readership suitability has not been assessed."
                            : "No listening-situation recommendation is asserted.");
        return new Result(
                List.copyOf(sections.getOrDefault("QUICK_UNDERSTANDING", List.of())),
                List.copyOf(sections.getOrDefault("DOCUMENTED_CONTEXT", List.of())),
                List.copyOf(sections.getOrDefault("IDEAS", List.of())),
                List.copyOf(sections.getOrDefault("SUITABILITY", List.of())),
                List.copyOf(missing));
    }
}
