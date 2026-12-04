package kz.shapshan.catalog;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import kz.shapshan.integrations.*;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

@Testcontainers
@SpringBootTest(properties = "research.workers-enabled=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogIT {
    @Container
    static final PostgreSQLContainer DB = new PostgreSQLContainer("postgres:17.12-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", DB::getJdbcUrl);
        r.add("spring.datasource.username", DB::getUsername);
        r.add("spring.datasource.password", DB::getPassword);
    }

    @Autowired CatalogStore store;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @MockitoBean OpenLibrary provider;

    @BeforeEach
    void clean() {
        jdbc.execute(
                "TRUNCATE"
                    + " content_items,contributors,content_contributors,book_editions,external_identifiers,sources,evidence_records"
                    + " CASCADE");
    }

    Metadata sample(String work, String edition) {
        var now = Instant.parse("2026-11-29T00:00:00Z");
        return new Metadata(
                work,
                "Same title",
                null,
                List.of(new Metadata.Author("OL2A", "Author", now)),
                edition == null
                        ? null
                        : new Metadata.Edition(
                                edition,
                                "Edition",
                                "2001",
                                List.of("eng"),
                                List.of("Publisher"),
                                List.of("9780306406157"),
                                now),
                now);
    }

    @Test
    void migrationAndProvenanceRoundTrip() {
        UUID id = store.persist(sample("OL1W", "OL3M"));
        var b = store.find(id);
        assertThat(b.editions()).hasSize(1);
        assertThat(b.authors().getFirst().name()).isEqualTo("Author");
        assertThat(b.firstPublication()).isNull();
        assertThat(b.editions().getFirst().isbn13()).containsExactly("9780306406157");
        var sources = store.sources(id);
        assertThat(sources).hasSize(3);
        assertThat(sources)
                .allSatisfy(
                        s -> {
                            assertThat(s.url()).startsWith("https://openlibrary.org/");
                            assertThat(s.evidence()).isNotEmpty();
                            assertThat(s.evidence())
                                    .allSatisfy(
                                            e ->
                                                    assertThat(e.evidenceType())
                                                            .isEqualTo(
                                                                    "SOURCE_SUPPORTED_METADATA"));
                        });
        assertThat(
                        jdbc.queryForObject(
                                "SELECT count(*) FROM flyway_schema_history WHERE success",
                                Integer.class))
                .isEqualTo(4);
    }

    @Test
    void concurrentCreationReturnsOneCanonicalIdentity() throws Exception {
        var metadata = sample("OL1W", "OL3M");
        Set<UUID> ids = new HashSet<>();
        try (var executor = Executors.newFixedThreadPool(8)) {
            var gate = new CountDownLatch(1);
            List<Future<UUID>> tasks = new ArrayList<>();
            for (int i = 0; i < 8; i++)
                tasks.add(
                        executor.submit(
                                () -> {
                                    gate.await();
                                    return store.persist(metadata);
                                }));
            gate.countDown();
            for (var f : tasks) ids.add(f.get(20, TimeUnit.SECONDS));
        }
        assertThat(ids).hasSize(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM content_items", Integer.class))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM book_editions", Integer.class))
                .isEqualTo(1);
        assertThat(store.sources(ids.iterator().next())).hasSize(3);
    }

    @Test
    void concurrentWorksWithReversedSharedAuthorsDoNotDeadlock() throws Exception {
        var now = Instant.now();
        var a = new Metadata.Author("OL2A", "A", now);
        var b = new Metadata.Author("OL3A", "B", now);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var gate = new CountDownLatch(1);
            var first =
                    executor.submit(
                            () -> {
                                gate.await();
                                return store.persist(
                                        new Metadata(
                                                "OL1W", "One", null, List.of(a, b), null, now));
                            });
            var second =
                    executor.submit(
                            () -> {
                                gate.await();
                                return store.persist(
                                        new Metadata(
                                                "OL4W", "Two", null, List.of(b, a), null, now));
                            });
            gate.countDown();
            assertThat(store.find(first.get(15, TimeUnit.SECONDS)).authors())
                    .extracting(BookDetails.Contributor::name)
                    .containsExactly("A", "B");
            assertThat(store.find(second.get(15, TimeUnit.SECONDS)).authors())
                    .extracting(BookDetails.Contributor::name)
                    .containsExactly("B", "A");
        }
    }

    @Test
    void invalidIsbnInsertIsRejectedByDatabaseChecksum() {
        UUID id = store.persist(sample("OL1W", "OL3M"));
        UUID edition =
                jdbc.queryForObject(
                        "SELECT id FROM book_editions WHERE content_id=?", UUID.class, id);
        assertThatThrownBy(
                        () ->
                                jdbc.update(
                                        "INSERT INTO external_identifiers VALUES (?,?)",
                                        edition,
                                        "9780306406158"))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void unexpectedErrorsAreRedactedAndUnsupportedMethodsAre405() throws Exception {
        when(provider.search(any()))
                .thenThrow(new RuntimeException("secret JDBC credentials must not leak"));
        mvc.perform(get("/api/v1/search").param("q", "redact"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("The request could not be completed."));
        mvc.perform(
                        post("/api/v1/search")
                                .header("X-ShapShan-Guest", "1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void equalTitlesDoNotMergeAndEditionsRemainDistinct() {
        UUID first = store.persist(sample("OL1W", "OL3M"));
        assertThat(store.persist(sample("OL1W", "OL4M"))).isEqualTo(first);
        UUID second = store.persist(sample("OL5W", null));
        assertThat(second).isNotEqualTo(first);
        assertThat(store.find(first).editions()).hasSize(2);
    }

    @Test
    void conflictRollsBackTheEntireNewWorkAndItsProvenance() {
        store.persist(sample("OL1W", "OL3M"));
        assertThatThrownBy(() -> store.persist(sample("OL5W", "OL3M")))
                .isInstanceOf(kz.shapshan.shared.ApiFailure.class);
        assertThat(
                        jdbc.queryForObject(
                                "SELECT count(*) FROM content_items WHERE work_id='OL5W'",
                                Integer.class))
                .isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sources", Integer.class)).isEqualTo(3);
    }

    @Test
    void databaseEnforcesForeignKeysAndUniqueIdentity() {
        store.persist(sample("OL1W", null));
        assertThatThrownBy(
                        () ->
                                jdbc.update(
                                        "INSERT INTO content_items(id,work_id,title,retrieved_at)"
                                                + " VALUES (?,'OL1W','x',now())",
                                        UUID.randomUUID()))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        assertThatThrownBy(
                        () ->
                                jdbc.update(
                                        "INSERT INTO content_contributors VALUES (?,?,0)",
                                        UUID.randomUUID(),
                                        UUID.randomUUID()))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        assertThatThrownBy(
                        () ->
                                jdbc.update(
                                        "INSERT INTO content_items(id,work_id,title,retrieved_at)"
                                                + " VALUES (?,'bad','x',now())",
                                        UUID.randomUUID()))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void resolutionRetrievalSourcesAndMissingContentContracts() throws Exception {
        when(provider.resolve("OL1W", "OL3M")).thenReturn(sample("OL1W", "OL3M"));
        String body =
                mvc.perform(
                                post("/api/v1/catalog/books/resolve")
                                        .header("X-ShapShan-Guest", "1")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"workId\":\"OL1W\",\"editionId\":\"OL3M\"}"))
                        .andExpect(status().isOk())
                        .andExpect(header().exists("Location"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        UUID id =
                UUID.fromString(
                        tools.jackson.databind.json.JsonMapper.builder()
                                .build()
                                .readTree(body)
                                .get("id")
                                .asText());
        mvc.perform(get("/api/v1/content/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workId").value("OL1W"))
                .andExpect(jsonPath("$.editions[0].editionId").value("OL3M"));
        mvc.perform(get("/api/v1/content/" + id + "/sources"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
        mvc.perform(get("/api/v1/content/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        mvc.perform(get("/api/v1/content/not-a-uuid")).andExpect(status().isBadRequest());
    }

    @Test
    void searchValidationAndProviderErrorMapping() throws Exception {
        mvc.perform(get("/api/v1/search").param("q", " ")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/search").param("q", "x").param("size", "41"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/search").param("q", "x").param("mode", "UNKNOWN"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/search").param("q", "9780306406158").param("mode", "ISBN"))
                .andExpect(status().isBadRequest());
        when(provider.search(any()))
                .thenThrow(new kz.shapshan.shared.ApiFailure(503, "Provider paused.", 10));
        mvc.perform(get("/api/v1/search").param("q", "valid"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Retry-After", "10"))
                .andExpect(jsonPath("$.detail").value("Provider paused."));
    }

    @Test
    void guestMutationRequiresCustomHeaderAndBoundedJson() throws Exception {
        mvc.perform(
                        post("/api/v1/catalog/books/resolve")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"workId\":\"OL1W\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(
                        post("/api/v1/catalog/books/resolve")
                                .header("X-ShapShan-Guest", "1")
                                .header("Sec-Fetch-Site", "cross-site")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(
                        post("/api/v1/catalog/books/resolve")
                                .header("X-ShapShan-Guest", "1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"workId\":\"https://evil.test\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
