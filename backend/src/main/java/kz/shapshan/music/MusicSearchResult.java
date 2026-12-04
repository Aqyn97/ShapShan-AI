package kz.shapshan.music;

import java.util.*;

public record MusicSearchResult(
        String contentType,
        List<Candidate> results,
        int total,
        int page,
        int size,
        java.time.Instant retrievedAt) {
    public MusicSearchResult(
            String contentType, List<Candidate> results, int total, int page, int size) {
        this(contentType, results, total, page, size, java.time.Instant.now());
    }

    public record Candidate(
            UUID recordingId,
            String title,
            List<MusicMetadata.ArtistCredit> artistCredits,
            Long durationMs,
            String disambiguation,
            List<MusicMetadata.Release> releases) {}
}
