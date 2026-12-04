package kz.shapshan.integrations;

import com.github.benmanes.caffeine.cache.*;

import kz.shapshan.search.*;
import kz.shapshan.shared.ApiFailure;

import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import tools.jackson.databind.JsonNode;

import java.time.*;
import java.util.*;

@Service
public class OpenLibrary {
    private final OpenLibraryClient client;
    private final Cache<SearchRequest, SearchResult> searches =
            Caffeine.newBuilder()
                    .maximumWeight(16_000_000)
                    .weigher(
                            (SearchRequest k, SearchResult v) ->
                                    kz.shapshan.providers.CacheBudget.weight(v, 16_000))
                    .expireAfterWrite(Duration.ofMinutes(10))
                    .build();
    private final Cache<String, Metadata> metadata =
            Caffeine.newBuilder()
                    .maximumWeight(16_000_000)
                    .weigher(
                            (String k, Metadata v) ->
                                    kz.shapshan.providers.CacheBudget.weight(v, 32_000))
                    .expireAfterWrite(Duration.ofHours(1))
                    .build();

    public OpenLibrary(OpenLibraryClient client) {
        this.client = client;
    }

    public SearchResult search(SearchRequest request) {
        return searches.get(request, this::loadSearch);
    }

    private SearchResult loadSearch(SearchRequest r) {
        if (r.mode() == SearchRequest.Mode.ISBN) {
            try {
                JsonNode edition = client.get(client.uri("/isbn/" + r.q() + ".json"));
                String id = identifier(edition.path("key").asText(), 'M');
                List<String> works = keys(edition.path("works"), 'W');
                if (id == null || works.isEmpty()) throw OpenLibraryClient.unavailable();
                // Never guess between multiple work relationships; each is a selectable candidate.
                List<SearchResult.Candidate> candidates =
                        works.stream()
                                .map(
                                        work ->
                                                new SearchResult.Candidate(
                                                        work,
                                                        id,
                                                        requiredTitle(edition),
                                                        List.of(),
                                                        null,
                                                        null,
                                                        text(edition, "publish_date", 200)))
                                .toList();
                int start = Math.min(candidates.size(), (r.page() - 1) * r.size());
                int end = Math.min(candidates.size(), start + r.size());
                return new SearchResult(
                        candidates.subList(start, end), candidates.size(), r.page(), r.size());
            } catch (ApiFailure ex) {
                if (ex.status() == 404) return new SearchResult(List.of(), 0, r.page(), r.size());
                throw ex;
            }
        }
        var uri =
                UriComponentsBuilder.fromUri(client.uri("/search.json"))
                        .queryParam(
                                r.mode() == SearchRequest.Mode.TITLE ? "title" : "author",
                                "{query}")
                        .queryParam(
                                "fields",
                                "key,title,author_name,author_key,first_publish_year,edition_count")
                        .queryParam("page", r.page())
                        .queryParam("limit", r.size());
        var values = new HashMap<String, String>();
        values.put("query", r.q());
        if (!r.author().isBlank()) {
            uri.queryParam("author", "{author}");
            values.put("author", r.author());
        }
        JsonNode root = client.get(uri.encode().buildAndExpand(values).toUri());
        if (!root.path("docs").isArray() || !root.path("numFound").canConvertToLong())
            throw OpenLibraryClient.unavailable();
        List<SearchResult.Candidate> results = new ArrayList<>();
        for (JsonNode doc : root.path("docs")) {
            if (results.size() >= r.size()) break;
            String work = identifier(doc.path("key").asText(), 'W');
            if (work == null || text(doc, "title", 1000) == null) continue;
            results.add(
                    new SearchResult.Candidate(
                            work,
                            null,
                            text(doc, "title", 1000),
                            strings(doc.path("author_name"), 12, 500),
                            integer(doc, "first_publish_year"),
                            integer(doc, "edition_count"),
                            null));
        }
        return new SearchResult(
                List.copyOf(results),
                Math.max(0, root.path("numFound").asLong()),
                r.page(),
                r.size());
    }

    public Metadata resolve(String workId, String editionId) {
        requireId(workId, 'W');
        if (editionId != null) requireId(editionId, 'M');
        return metadata.get(
                workId + ":" + (editionId == null ? "" : editionId),
                ignored -> loadMetadata(workId, editionId));
    }

    private Metadata loadMetadata(String workId, String editionId) {
        JsonNode work = client.get(client.uri("/works/" + workId + ".json"));
        if (!workId.equals(identifier(work.path("key").asText(), 'W')))
            throw OpenLibraryClient.unavailable();
        String title = requiredTitle(work);
        List<Metadata.Author> authors = new ArrayList<>();
        if (work.path("authors").size() > 12) throw OpenLibraryClient.unavailable();
        Set<String> seen = new HashSet<>();
        for (JsonNode author : work.path("authors")) {
            String id = identifier(author.path("author").path("key").asText(), 'A');
            if (id == null || !seen.add(id)) continue;
            JsonNode detail = client.get(client.uri("/authors/" + id + ".json"));
            if (!id.equals(identifier(detail.path("key").asText(), 'A')))
                throw OpenLibraryClient.unavailable();
            authors.add(new Metadata.Author(id, text(detail, "name", 500), Instant.now()));
        }
        Metadata.Edition edition = null;
        if (editionId != null) {
            JsonNode e = client.get(client.uri("/books/" + editionId + ".json"));
            if (!editionId.equals(identifier(e.path("key").asText(), 'M')))
                throw OpenLibraryClient.unavailable();
            if (!keys(e.path("works"), 'W').contains(workId))
                throw new ApiFailure(409, "This edition is not linked to the selected work.");
            Set<String> isbns = new LinkedHashSet<>();
            for (String field : List.of("isbn_10", "isbn_13")) {
                for (String isbn : strings(e.path(field), 40, 30)) {
                    try {
                        isbns.add(Isbn.isbn13(isbn));
                    } catch (ApiFailure ignored) {
                        /* Invalid provider ISBNs are not persisted. */
                    }
                }
            }
            edition =
                    new Metadata.Edition(
                            editionId,
                            requiredTitle(e),
                            text(e, "publish_date", 200),
                            keys(e.path("languages"), 'L'),
                            strings(e.path("publishers"), 30, 500),
                            List.copyOf(isbns),
                            Instant.now());
        }
        return new Metadata(
                workId,
                title,
                text(work, "first_publish_date", 200),
                List.copyOf(authors),
                edition,
                Instant.now());
    }

    public static void requireId(String id, char type) {
        if (id == null || !id.matches("OL[0-9]{1,15}" + type))
            throw new ApiFailure(400, "Invalid Open Library identifier.");
    }

    static String identifier(String key, char type) {
        String prefix = type == 'W' ? "/works/" : type == 'M' ? "/books/" : "/authors/";
        String id = key.startsWith(prefix) ? key.substring(prefix.length()) : key;
        return id.matches("OL[0-9]{1,15}" + type) ? id : null;
    }

    static List<String> keys(JsonNode array, char type) {
        if (!array.isArray()) return List.of();
        List<String> result = new ArrayList<>();
        for (JsonNode n : array) {
            if (result.size() >= 40) break;
            String value = n.path("key").asText();
            if (type == 'L') {
                if (value.matches("/languages/[a-z]{3}")) result.add(value.substring(11));
            } else {
                String id = identifier(value, type);
                if (id != null && !result.contains(id)) result.add(id);
            }
        }
        return List.copyOf(result);
    }

    static List<String> strings(JsonNode node, int limit, int length) {
        if (!node.isArray()) return List.of();
        List<String> result = new ArrayList<>();
        for (JsonNode n : node) {
            if (result.size() >= limit) break;
            if (n.isTextual() && !n.asText().isBlank() && n.asText().length() <= length)
                result.add(n.asText());
        }
        return List.copyOf(result);
    }

    static String text(JsonNode n, String field, int max) {
        JsonNode value = n.path(field);
        return value.isTextual() && !value.asText().isBlank() && value.asText().length() <= max
                ? value.asText()
                : null;
    }

    static String requiredTitle(JsonNode n) {
        String title = text(n, "title", 1000);
        if (title == null) throw OpenLibraryClient.unavailable();
        return title;
    }

    static Integer integer(JsonNode n, String field) {
        return n.path(field).isIntegralNumber() && n.path(field).canConvertToInt()
                ? n.path(field).asInt()
                : null;
    }
}
