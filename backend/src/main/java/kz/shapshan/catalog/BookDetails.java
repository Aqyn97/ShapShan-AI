package kz.shapshan.catalog;

import java.time.Instant;
import java.util.*;

public record BookDetails(
        UUID id,
        String workId,
        String title,
        String firstPublication,
        Instant retrievedAt,
        List<Contributor> authors,
        List<Edition> editions) {
    public record Contributor(String authorId, String name) {}

    public record Edition(
            String editionId,
            String title,
            String publicationDate,
            List<String> languages,
            List<String> publishers,
            List<String> isbn13,
            Instant retrievedAt) {}
}
