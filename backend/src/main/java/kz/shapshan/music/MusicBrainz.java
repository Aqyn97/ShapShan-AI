package kz.shapshan.music;

import com.github.benmanes.caffeine.cache.*;

import kz.shapshan.shared.ApiFailure;

import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.time.*;
import java.util.*;

/** A single shared HTTP client serves discovery and bounded selected-recording collection. */
@Service
public class MusicBrainz {
    private final MusicHttpClient http;
    private final MusicProperties config;
    private final Cache<MusicQuery, MusicSearchResult> searches =
            Caffeine.newBuilder()
                    .maximumWeight(16_000_000)
                    .weigher(
                            (MusicQuery k, MusicSearchResult v) ->
                                    kz.shapshan.providers.CacheBudget.weight(v, 32_000))
                    .expireAfterWrite(Duration.ofMinutes(10))
                    .build();
    private final Cache<UUID, MusicMetadata> recordings =
            Caffeine.newBuilder()
                    .maximumWeight(8_000_000)
                    .weigher(
                            (UUID k, MusicMetadata v) ->
                                    kz.shapshan.providers.CacheBudget.weight(v, 40_000))
                    .expireAfterWrite(Duration.ofHours(1))
                    .build();

    public MusicBrainz(MusicHttpClient http, MusicProperties config) {
        this.http = http;
        this.config = config;
    }

    private URI uri(String path, Map<String, Object> params) {
        var builder = UriComponentsBuilder.fromUri(config.baseUrl()).path(path);
        var variables = new LinkedHashMap<String, Object>();
        int i = 0;
        for (var e : params.entrySet()) {
            String name = "p" + i++;
            builder.queryParam(e.getKey(), "{" + name + "}");
            variables.put(name, e.getValue());
        }
        return builder.encode().buildAndExpand(variables).toUri();
    }

    public MusicSearchResult search(MusicQuery query) {
        return searches.get(
                query,
                q -> {
                    var root =
                            http.get(
                                    uri(
                                            "recording",
                                            Map.of(
                                                    "query",
                                                    q.lucene(),
                                                    "limit",
                                                    q.size(),
                                                    "offset",
                                                    (q.page() - 1) * q.size(),
                                                    "fmt",
                                                    "json")));
                    if (!root.path("recordings").isArray()
                            || !root.path("count").isInt()
                            || root.path("count").asInt() < 0) throw invalid();
                    var result = new ArrayList<MusicSearchResult.Candidate>();
                    for (var r : root.path("recordings")) {
                        if (result.size() >= q.size()) break;
                        result.add(
                                new MusicSearchResult.Candidate(
                                        id(r, "id"),
                                        text(r, "title", 1000, true),
                                        artists(r, new ArrayList<>()),
                                        duration(r),
                                        text(r, "disambiguation", 1000, false),
                                        releaseSummaries(r, 2)));
                    }
                    return new MusicSearchResult(
                            "MUSIC",
                            List.copyOf(result),
                            root.path("count").asInt(),
                            q.page(),
                            q.size());
                });
    }

    public MusicMetadata resolve(String identifier) {
        UUID requested = MusicQuery.mbid(identifier);
        return recordings.get(requested, this::collect);
    }

    private MusicMetadata collect(UUID requested) {
        JsonNode root =
                http.get(
                        uri(
                                "recording/" + requested,
                                Map.of(
                                        "inc",
                                        "artist-credits releases release-groups work-rels"
                                                + " work-level-rels artist-rels",
                                        "fmt",
                                        "json")));
        if (!id(root, "id").equals(requested))
            throw new ApiFailure(
                    409,
                    "The provider returned a different recording identity. Select its current"
                            + " identifier.");
        var coverage = new ArrayList<String>();
        coverage.add(
                "Selected snapshot: at most 12 artist credits, 3 compositions, 5 releases, and 20"
                    + " allowlisted credits per entity. At most two release detail lookups; this is"
                    + " not an exhaustive release history.");
        var artistCredits = artists(root, coverage);
        var credits = new ArrayList<MusicMetadata.Credit>();
        var works = new ArrayList<MusicMetadata.Work>();
        var sourceList = new ArrayList<MusicMetadata.Source>();
        Instant retrieved = Instant.now();
        var fields = new LinkedHashMap<String, Object>();
        fields.put("recordingId", requested);
        fields.put("title", text(root, "title", 1000, true));
        fields.put("artistCredits", artistCredits);
        fields.put("durationMs", duration(root));
        fields.put("disambiguation", text(root, "disambiguation", 1000, false));
        readCredits(root, "RECORDING", requested, credits, fields, coverage);
        for (var relation : array(root, "relations")) {
            if (!"work".equals(relation.path("target-type").asString())
                    || !"performance".equals(relation.path("type").asString())
                    || !"forward".equals(relation.path("direction").asString())) continue;
            if (works.size() >= 3) {
                coverage.add("Additional composition links were omitted by the collection bound.");
                break;
            }
            var w = relation.path("work");
            UUID wid = id(w, "id");
            if (works.stream().anyMatch(x -> x.id().equals(wid))) continue;
            String name = text(w, "title", 1000, false);
            var performance = new LinkedHashMap<String, Object>();
            performance.put("typeId", id(relation, "type-id"));
            performance.put("direction", text(relation, "direction", 20, true));
            var performanceAttributes = new ArrayList<String>();
            for (var a : array(relation, "attributes")) {
                if (!a.isString()
                        || a.asString().length() > 200
                        || performanceAttributes.size() >= 8) throw invalid();
                performanceAttributes.add(a.asString());
            }
            performance.put("attributes", List.copyOf(performanceAttributes));
            performance.put("begin", MusicQuery.date(text(relation, "begin", 10, false)));
            performance.put("end", MusicQuery.date(text(relation, "end", 10, false)));
            works.add(new MusicMetadata.Work(wid, name, performance));
            var wf = new LinkedHashMap<String, Object>();
            wf.put("workId", wid);
            wf.put("workTitle", name);
            readCredits(w, "WORK", wid, credits, wf, coverage);
            sourceList.add(new MusicMetadata.Source("work", wid, retrieved, wf));
        }
        var releaseValues = releaseSummaries(root, 5);
        var normalizedReleases = new ArrayList<MusicMetadata.Release>();
        int lookups = 0;
        for (var summary : releaseValues) {
            var release = summary;
            Instant at = retrieved;
            var rf = new LinkedHashMap<String, Object>();
            if (lookups++ < 2) {
                try {
                    JsonNode detailed =
                            http.get(
                                    uri(
                                            "release/" + summary.id(),
                                            Map.of(
                                                    "inc",
                                                    "release-groups artist-rels",
                                                    "fmt",
                                                    "json")));
                    if (!id(detailed, "id").equals(summary.id())) throw invalid();
                    release = release(detailed);
                    at = Instant.now();
                    readCredits(detailed, "RELEASE", release.id(), credits, rf, coverage);
                } catch (ApiFailure failure) {
                    coverage.add(
                            "Release-level credits unavailable for a sampled release; existing"
                                    + " release core fields were retained.");
                }
            }
            normalizedReleases.add(release);
            rf.put("releaseId", release.id());
            rf.put("releaseTitle", release.title());
            rf.put("releaseDate", release.date());
            sourceList.add(new MusicMetadata.Source("release", release.id(), at, rf));
            if (release.releaseGroupId() != null) {
                var gf = new LinkedHashMap<String, Object>();
                gf.put("releaseGroupId", release.releaseGroupId());
                gf.put("releaseGroupTitle", release.releaseGroupTitle());
                gf.put("releaseGroupType", release.primaryType());
                UUID gid = release.releaseGroupId();
                if (sourceList.stream()
                        .noneMatch(
                                s ->
                                        s.entityType().equals("release-group")
                                                && s.entityId().equals(gid)))
                    sourceList.add(
                            new MusicMetadata.Source(
                                    "release-group", release.releaseGroupId(), at, gf));
            }
        }
        if (root.path("releases").size() > 5)
            coverage.add(
                    "Additional linked releases were omitted; MusicBrainz lookup itself caps linked"
                            + " entities at 25.");
        fields.put("compositionLinks", List.copyOf(works));
        fields.put("coverage", List.copyOf(coverage));
        sourceList.addFirst(new MusicMetadata.Source("recording", requested, retrieved, fields));
        return new MusicMetadata(
                requested,
                (String) fields.get("title"),
                duration(root),
                (String) fields.get("disambiguation"),
                artistCredits,
                List.copyOf(works),
                List.copyOf(normalizedReleases),
                List.copyOf(credits),
                List.copyOf(coverage),
                List.copyOf(sourceList),
                retrieved);
    }

    private static List<MusicMetadata.ArtistCredit> artists(JsonNode node, List<String> coverage) {
        var result = new ArrayList<MusicMetadata.ArtistCredit>();
        var list = node.path("artist-credit");
        if (list.isMissingNode() || list.isNull()) return List.of();
        if (!list.isArray()) throw invalid();
        for (var c : list) {
            if (result.size() == 12) {
                coverage.add("Additional artist credits were omitted.");
                break;
            }
            var a = c.path("artist");
            String name = text(a, "name", 500, true);
            String credited = text(c, "name", 500, false);
            String join = text(c, "joinphrase", 100, false);
            result.add(
                    new MusicMetadata.ArtistCredit(
                            id(a, "id"),
                            name,
                            credited == null ? name : credited,
                            join == null ? "" : join));
        }
        return List.copyOf(result);
    }

    private static List<MusicMetadata.Release> releaseSummaries(JsonNode node, int maximum) {
        var result = new ArrayList<MusicMetadata.Release>();
        for (var r : array(node, "releases")) {
            if (result.size() == maximum) break;
            var value = release(r);
            if (result.stream().noneMatch(x -> x.id().equals(value.id()))) result.add(value);
        }
        return List.copyOf(result);
    }

    private static MusicMetadata.Release release(JsonNode r) {
        var g = r.path("release-group");
        UUID group = g.isObject() ? id(g, "id") : null;
        return new MusicMetadata.Release(
                id(r, "id"),
                text(r, "title", 1000, true),
                MusicQuery.date(text(r, "date", 10, false)),
                group,
                text(g, "title", 1000, false),
                text(g, "primary-type", 100, false));
    }

    private static final Set<String> ROLES =
            Set.of(
                    "composer",
                    "lyricist",
                    "writer",
                    "producer",
                    "co-producer",
                    "executive producer",
                    "engineer",
                    "mix",
                    "mastering",
                    "performer",
                    "vocal",
                    "instrument");

    private static void readCredits(
            JsonNode entity,
            String scope,
            UUID entityId,
            List<MusicMetadata.Credit> all,
            Map<String, Object> fields,
            List<String> coverage) {
        int count = 0;
        for (var r : array(entity, "relations")) {
            String role = r.path("type").asString("");
            if (!"artist".equals(r.path("target-type").asString())
                    || !ROLES.contains(role)
                    || (scope.equals("WORK")
                            && !Set.of("composer", "lyricist", "writer").contains(role))
                    || (!scope.equals("WORK")
                            && Set.of("composer", "lyricist", "writer").contains(role))) continue;
            if (count >= 20 || all.size() >= 30) {
                coverage.add(
                        "Additional " + scope.toLowerCase(Locale.ROOT) + " credits were omitted.");
                break;
            }
            String direction = r.path("direction").asString("");
            if (!Set.of("forward", "backward").contains(direction)) continue;
            var artist = r.path("artist");
            var attributes = new ArrayList<String>();
            for (var a : array(r, "attributes")) {
                if (!a.isString() || a.asString().length() > 200 || attributes.size() >= 8)
                    throw invalid();
                attributes.add(a.asString());
            }
            var value =
                    new MusicMetadata.Credit(
                            scope,
                            entityId,
                            id(artist, "id"),
                            text(artist, "name", 500, true),
                            role,
                            id(r, "type-id"),
                            direction,
                            empty(text(r, "source-credit", 500, false)),
                            empty(text(r, "target-credit", 500, false)),
                            List.copyOf(attributes),
                            attributes(r, "attribute-values", attributes),
                            attributes(r, "attribute-credits", attributes),
                            MusicQuery.date(text(r, "begin", 10, false)),
                            MusicQuery.date(text(r, "end", 10, false)),
                            r.path("ended").isBoolean() ? r.path("ended").asBoolean() : null);
            if (all.contains(value)) continue;
            all.add(value);
            fields.put("credit." + scope + "." + count++, value);
        }
    }

    private static Map<String, String> attributes(JsonNode node, String key, List<String> names) {
        var result = new LinkedHashMap<String, String>();
        for (String name : names) {
            var value = node.path(key).path(name);
            if (value.isMissingNode() || value.isNull()) continue;
            if (!value.isString() || value.asString().length() > 500) throw invalid();
            result.put(name, value.asString());
        }
        return Map.copyOf(result);
    }

    private static JsonNode array(JsonNode node, String field) {
        var value = node.path(field);
        if (value.isMissingNode() || value.isNull())
            return new tools.jackson.databind.json.JsonMapper().createArrayNode();
        if (!value.isArray()) throw invalid();
        return value;
    }

    private static String empty(String value) {
        return value == null ? "" : value;
    }

    private static UUID id(JsonNode node, String key) {
        try {
            return MusicQuery.mbid(node.path(key).asString());
        } catch (Exception ex) {
            throw invalid();
        }
    }

    private static Long duration(JsonNode n) {
        var v = n.path("length");
        if (v.isNull() || v.isMissingNode()) return null;
        if (!v.isIntegralNumber() || v.asLong() < 0 || v.asLong() > 86400000) throw invalid();
        return v.asLong();
    }

    private static String text(JsonNode n, String field, int max, boolean required) {
        var v = n.path(field);
        if (v.isNull() || v.isMissingNode()) {
            if (required) throw invalid();
            return null;
        }
        if (!v.isString() || v.asString().length() > max || (required && v.asString().isBlank()))
            throw invalid();
        return v.asString();
    }

    private static ApiFailure invalid() {
        return new ApiFailure(502, "The music provider returned unusable core metadata.");
    }
}
