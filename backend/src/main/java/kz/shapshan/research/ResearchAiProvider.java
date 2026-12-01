package kz.shapshan.research;

import java.util.List;

public interface ResearchAiProvider {
    record Output(String selection, int inputTokens, int outputTokens) {}

    default String modelId() {
        return "openai/gpt-oss-20b";
    }

    boolean enabled();

    Output select(List<ResearchStore.Fact> evidence);
}
