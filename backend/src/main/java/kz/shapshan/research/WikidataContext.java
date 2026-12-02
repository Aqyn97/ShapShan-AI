package kz.shapshan.research;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import tools.jackson.databind.*;

import java.net.http.HttpClient;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;

/** Optional, exact external-ID enrichment. No title matching, arbitrary URLs or SPARQL. */
@Service
public class WikidataContext {
    private final boolean enabled;
    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final RestClient http;
    private final TransactionTemplate tx;
    private long nextRequest;
    private long pauseUntil;

    public WikidataContext(
            @Value("${research.wikidata-enabled:false}") boolean enabled,
            JdbcTemplate db,
            ObjectMapper json,
            PlatformTransactionManager manager) {
        this.enabled = enabled;
        this.db = db;
        this.json = json;
        tx = new TransactionTemplate(manager);
        var factory =
                new JdkClientHttpRequestFactory(
                        HttpClient.newBuilder()
                                .connectTimeout(Duration.ofSeconds(3))
                                .followRedirects(HttpClient.Redirect.NEVER)
                                .build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        http =
                RestClient.builder()
                        .requestFactory(factory)
                        .defaultHeader("User-Agent", "ShapShanAI/0.2 (https://github.com/Aqyn97)")
                        .build();
    }

    private synchronized JsonNode read(java.net.URI uri) {
        if (System.currentTimeMillis() < pauseUntil)
            throw new IllegalStateException("Provider paused");
        try {
            long wait = nextRequest - System.currentTimeMillis();
            if (wait > 0) Thread.sleep(wait);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException();
        }
        nextRequest = System.currentTimeMillis() + 1000;
        return http.get()
                .uri(uri)
                .exchange(
                        (req, res) -> {
                            if (res.getStatusCode().value() == 429) {
                                long seconds =
                                        kz.shapshan.integrations.OpenLibraryClient.retrySeconds(
                                                res.getHeaders().getFirst("Retry-After"));
                                pauseUntil =
                                        System.currentTimeMillis()
                                                + Math.min(seconds, 86400 * 365L) * 1000;
                                throw new IllegalStateException();
                            }
                            if (res.getStatusCode().value() != 200)
                                throw new IllegalStateException();
                            byte[] bytes = res.getBody().readNBytes(524289);
                            if (bytes.length > 524288) throw new IllegalStateException();
                            return json.readTree(bytes);
                        });
    }

    public void enrich(UUID content) {
        if (!enabled) return;
        try {
            String work =
                    db.queryForObject(
                            "SELECT work_id FROM content_items WHERE id=?", String.class, content);
            if (!work.matches("OL[0-9]{1,15}W")) return;
            if (Boolean.TRUE.equals(
                    db.queryForObject(
                            "SELECT EXISTS(SELECT 1 FROM sources WHERE content_id=? AND"
                                    + " provider='WIKIDATA')",
                            Boolean.class,
                            content))) return;
            var search =
                    UriComponentsBuilder.fromUriString("https://www.wikidata.org/w/api.php")
                            .queryParam("action", "query")
                            .queryParam("list", "search")
                            .queryParam("srsearch", "{search}")
                            .queryParam("srnamespace", 0)
                            .queryParam("srlimit", 2)
                            .queryParam("format", "json")
                            .queryParam("maxlag", 5)
                            .encode()
                            .buildAndExpand(Map.of("search", "haswbstatement:P648=" + work))
                            .toUri();
            var matches = read(search).path("query").path("search");
            if (!matches.isArray() || matches.size() != 1) return;
            String id = matches.path(0).path("title").asString();
            if (!id.matches("Q[0-9]{1,15}")) return;
            var entity =
                    read(java.net.URI.create(
                                    "https://www.wikidata.org/wiki/Special:EntityData/"
                                            + id
                                            + ".json"))
                            .path("entities")
                            .path(id);
            var fields = verifiedFields(entity, work, json);
            if (fields.isEmpty()) return;
            tx.executeWithoutResult(
                    status -> {
                        UUID source = UUID.randomUUID();
                        int inserted =
                                db.update(
                                        "INSERT INTO"
                                            + " sources(id,content_id,provider,external_id,url,retrieved_at,policy)"
                                            + " VALUES (?,?,"
                                            + " 'WIKIDATA',?,?,?,'WIKIDATA_CC0_2026_12_01') ON"
                                            + " CONFLICT DO NOTHING",
                                        source,
                                        content,
                                        id,
                                        "https://www.wikidata.org/wiki/" + id,
                                        Timestamp.from(Instant.now()));
                        if (inserted == 1)
                            fields.forEach(
                                    (field, value) ->
                                            db.update(
                                                    "INSERT INTO"
                                                        + " evidence_records(id,source_id,field,value,evidence_type,storage_eligible,ai_eligible,publication_eligible,category)"
                                                        + " VALUES"
                                                        + " (?,?,?,?::jsonb,'SOURCE_SUPPORTED_METADATA',true,true,true,'CLASSIFICATION')",
                                                    UUID.randomUUID(),
                                                    source,
                                                    field,
                                                    value));
                    });
        } catch (Exception unavailable) {
            org.slf4j.LoggerFactory.getLogger(getClass())
                    .info(
                            "event=context_unavailable type={}",
                            unavailable.getClass().getSimpleName());
        }
    }

    static Map<String, String> verifiedFields(JsonNode entity, String work, ObjectMapper json) {
        boolean exact = false;
        for (var s : entity.path("claims").path("P648"))
            if (!"deprecated".equals(s.path("rank").asString())
                    && work.equals(s.path("mainsnak").path("datavalue").path("value").asString("")))
                exact = true;
        if (!exact) return Map.of();
        var fields = new LinkedHashMap<String, String>();
        for (String property : List.of("P31", "P136", "P921", "P364", "P577", "P166")) {
            var statements = json.createArrayNode();
            for (var statement : entity.path("claims").path(property)) {
                if (statements.size() >= 5) break;
                if (!"deprecated".equals(statement.path("rank").asString())
                        && statement.path("mainsnak").path("datavalue").isObject()) {
                    var normalized = json.createObjectNode();
                    normalized.set("value", statement.path("mainsnak").path("datavalue"));
                    normalized.set("qualifiers", statement.path("qualifiers"));
                    normalized.set("references", statement.path("references"));
                    statements.add(normalized);
                }
            }
            if (!statements.isEmpty() && statements.toString().length() < 4000)
                fields.put(property, statements.toString());
        }
        return fields;
    }
}
