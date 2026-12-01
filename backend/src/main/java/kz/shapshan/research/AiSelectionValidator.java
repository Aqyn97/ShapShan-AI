package kz.shapshan.research;

import org.springframework.stereotype.Component;

import tools.jackson.databind.*;

import java.util.*;

@Component
public class AiSelectionValidator {
    private final ObjectMapper json;

    public AiSelectionValidator(ObjectMapper json) {
        this.json = json;
    }

    public List<UUID> validate(String output, List<ResearchStore.Fact> allowed) {
        if (output.length() > 8192) throw new IllegalArgumentException("Oversized selection");
        JsonNode root =
                json.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(output);
        if (!root.isObject()
                || root.size() != 1
                || !root.has("evidenceIds")
                || !root.path("evidenceIds").isArray()
                || root.path("evidenceIds").size() > 20)
            throw new IllegalArgumentException("Invalid selection schema");
        Set<UUID> valid = new HashSet<>();
        allowed.forEach(f -> valid.add(f.id()));
        Set<UUID> seen = new HashSet<>();
        List<UUID> result = new ArrayList<>();
        for (var node : root.path("evidenceIds")) {
            if (!node.isString()) throw new IllegalArgumentException("Invalid evidence ID");
            UUID id = UUID.fromString(node.asString());
            if (!valid.contains(id) || !seen.add(id))
                throw new IllegalArgumentException("Unknown or duplicated evidence");
            result.add(id);
        }
        return List.copyOf(result);
    }
}
