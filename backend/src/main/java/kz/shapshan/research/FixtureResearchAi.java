package kz.shapshan.research;

import org.springframework.context.annotation.*;

import java.util.List;

/**
 * Synthetic provider is wired only in the isolated browser fixture profile. No external inference.
 */
@Configuration
@Profile("fixture")
public class FixtureResearchAi {
    @Bean
    @Primary
    public ResearchAiProvider syntheticResearchAi() {
        return new ResearchAiProvider() {
            public boolean enabled() {
                return true;
            }

            public String modelId() {
                return "DETERMINISTIC_FIXTURE";
            }

            public Output select(List<ResearchStore.Fact> facts) {
                String ids =
                        facts.stream()
                                .map(f -> "\"" + f.id() + "\"")
                                .collect(java.util.stream.Collectors.joining(","));
                return new Output("{\"evidenceIds\":[" + ids + "]}", 100, 10);
            }
        };
    }
}
