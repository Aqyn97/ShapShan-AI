package kz.shapshan.integrations;

import java.time.Instant;
import java.util.List;

public record Metadata(
        String workId,
        String title,
        String firstPublication,
        List<Author> authors,
        Edition edition,
        Instant retrievedAt) {
    public record Author(String id, String name, Instant retrievedAt) {}

    public record Edition(
            String id,
            String title,
            String publicationDate,
            List<String> languages,
            List<String> publishers,
            List<String> isbn13,
            Instant retrievedAt) {}
}
