package kz.shapshan.search;

import java.util.List;

public record SearchResult(
        List<Candidate> results, long total, int page, int size, java.time.Instant retrievedAt) {
    public SearchResult(List<Candidate> results, long total, int page, int size) {
        this(results, total, page, size, java.time.Instant.now());
    }

    public record Candidate(
            String workId,
            String editionId,
            String title,
            List<String> authors,
            Integer firstPublishYear,
            Integer editionCount,
            String publicationDate) {}
}
