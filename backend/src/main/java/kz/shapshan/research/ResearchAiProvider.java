package kz.shapshan.research;

import java.util.List;

public interface ResearchAiProvider {
    record Output(String selection, int inputTokens, int outputTokens, Integer totalTokens) {
        public Output(String selection, int inputTokens, int outputTokens) {
            this(selection, inputTokens, outputTokens, null);
        }
    }

    final class ProviderFailure extends RuntimeException {
        private final int status;

        public ProviderFailure(int status) {
            super("AI provider request failed");
            this.status = status;
        }

        public int status() {
            return status;
        }

        public boolean rejected() {
            return java.util.Set.of(0, 400, 401, 402, 403, 404, 405, 413, 415, 422, 429)
                    .contains(status);
        }
    }

    default String modelId() {
        return "openai/gpt-oss-20b";
    }

    boolean enabled();

    Output select(List<ResearchStore.Fact> evidence);

    default Output select(List<ResearchStore.Fact> evidence, String contentType) {
        return select(evidence);
    }
}
