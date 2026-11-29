package kz.shapshan.evidence;

import java.time.Instant;
import java.util.*;

public record SourceRecord(
        UUID id,
        String provider,
        String externalId,
        String url,
        Instant retrievedAt,
        String policy,
        List<Evidence> evidence) {
    public record Evidence(String field, Object value, String evidenceType) {}
}
