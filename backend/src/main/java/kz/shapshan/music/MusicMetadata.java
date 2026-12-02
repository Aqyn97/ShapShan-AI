package kz.shapshan.music;

import java.time.Instant;
import java.util.*;

public record MusicMetadata(
        UUID recordingId,
        String title,
        Long durationMs,
        String disambiguation,
        List<ArtistCredit> artistCredits,
        List<Work> works,
        List<Release> releases,
        List<Credit> credits,
        List<String> coverage,
        List<Source> sources,
        Instant retrievedAt) {
    public record ArtistCredit(
            UUID artistId, String artistName, String creditedName, String joinPhrase) {}

    public record Work(UUID id, String title, Map<String, Object> performance) {}

    public record Release(
            UUID id,
            String title,
            String date,
            UUID releaseGroupId,
            String releaseGroupTitle,
            String primaryType) {}

    public record Credit(
            String scope,
            UUID entityId,
            UUID artistId,
            String artistName,
            String role,
            UUID relationshipTypeId,
            String direction,
            String sourceCredit,
            String targetCredit,
            List<String> attributes,
            Map<String, String> attributeValues,
            Map<String, String> attributeCredits,
            String begin,
            String end,
            Boolean ended) {}

    public record Source(
            String entityType, UUID entityId, Instant retrievedAt, Map<String, Object> fields) {
        public Source {
            fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
        }
    }
}
