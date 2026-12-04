package kz.shapshan.providers;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import kz.shapshan.catalog.CatalogStore;
import kz.shapshan.integrations.Metadata;
import kz.shapshan.research.*;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.*;
import java.util.*;
import java.util.concurrent.*;

@Testcontainers
@SpringBootTest(properties = {"research.workers-enabled=false", "research.wikidata-enabled=false"})
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ReleaseIT {
    @Container
    static final PostgreSQLContainer DB = new PostgreSQLContainer("postgres:17.12-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", DB::getJdbcUrl);
        r.add("spring.datasource.username", DB::getUsername);
        r.add("spring.datasource.password", DB::getPassword);
    }

    @Autowired JdbcTemplate db;
    @Autowired ProviderCoordinator gate;
    @Autowired PlatformTransactionManager manager;
    @Autowired CatalogStore books;
    @Autowired ResearchStore research;
    @Autowired ResearchWorker worker;
    @Autowired ContextLibrary contexts;
    @Autowired MockMvc mvc;
    UUID content;

    @BeforeEach
    void setup() {
        db.execute("TRUNCATE content_items,contributors CASCADE");
        db.update(
                "UPDATE provider_control SET next_allowed_at='-infinity',paused_until='-infinity'");
        content =
                books.persist(
                        new Metadata(
                                "OL45804W",
                                "Fantastic Mr Fox",
                                null,
                                List.of(),
                                null,
                                Instant.EPOCH));
    }

    UUID report() {
        contexts.enrich(content);
        research.submit(content, false, "release-test");
        WorkerHarness.run(worker, research.acquire(UUID.randomUUID()).orElseThrow());
        return research.current(content).id();
    }

    @Test
    void independentInstancesSharePacing() throws Exception {
        var second = new ProviderCoordinator(db, manager);
        long started = System.nanoTime();
        try (var pool = Executors.newFixedThreadPool(4)) {
            var futures = new ArrayList<Future<?>>();
            for (int i = 0; i < 6; i++) {
                var chosen = i % 2 == 0 ? gate : second;
                futures.add(pool.submit(() -> chosen.await("MUSICBRAINZ", 50)));
            }
            for (var f : futures) f.get(10, TimeUnit.SECONDS);
        }
        assertThat(Duration.ofNanos(System.nanoTime() - started).toMillis())
                .isGreaterThanOrEqualTo(240);
    }

    @Test
    void pausesSurviveReconstructionAndDoNotDisableOtherProviders() {
        gate.pause("MUSICBRAINZ", 90);
        var restarted = new ProviderCoordinator(db, manager);
        assertThatThrownBy(() -> restarted.await("MUSICBRAINZ", 1000))
                .isInstanceOf(kz.shapshan.shared.ApiFailure.class);
        assertThatCode(() -> restarted.await("OPEN_LIBRARY", 10)).doesNotThrowAnyException();
    }

    @Test
    void extremePauseRemainsPersistentWithoutTimestampOverflow() {
        gate.pause("MUSICBRAINZ", Long.MAX_VALUE);
        assertThatThrownBy(() -> gate.await("MUSICBRAINZ", 1000))
                .isInstanceOf(kz.shapshan.shared.ApiFailure.class);
        assertThat(
                        db.queryForObject(
                                "SELECT paused_until::text FROM provider_control WHERE"
                                        + " provider='MUSICBRAINZ'",
                                String.class))
                .isEqualTo("infinity");
    }

    @Test
    void networkAdmissionCannotRunInsideAnExistingTransaction() {
        var tx = new TransactionTemplate(manager);
        assertThatThrownBy(
                        () ->
                                tx.execute(
                                        status -> {
                                            gate.await("OPEN_LIBRARY", 1000);
                                            return null;
                                        }))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void contextEnrichmentIsIdempotentAndProducesSourceLinkedUnderstanding() {
        contexts.enrich(content);
        contexts.enrich(content);
        assertThat(
                        db.queryForObject(
                                "SELECT count(*) FROM sources WHERE provider='EDITORIAL'",
                                Integer.class))
                .isEqualTo(1);
        var r = research.report(report());
        var original =
                (java.util.Map<?, ?>)
                        r.claims().stream()
                                .filter(f -> f.field().equals("editorial.overview"))
                                .findFirst()
                                .orElseThrow()
                                .value();
        assertThat(original.keySet().stream().map(Object::toString).toList())
                .contains("identityStatements", "sourceRevision", "reviewedAt", "version");
        var explanation = UnderstandingRenderer.render(r);
        assertThat(explanation.quickUnderstanding()).hasSize(1);
        assertThat(explanation.suitability())
                .allMatch(u -> u.kind().equals("EDITORIAL_SUGGESTION"));
        assertThat(explanation.quickUnderstanding().getFirst().sourceUrl())
                .isEqualTo("https://www.wikidata.org/wiki/Q2320903");
    }

    @Test
    void feedbackIsBoundedPrivateAndDoesNotMutateReport() throws Exception {
        UUID id = report();
        var before = research.report(id);
        for (int i = 0; i < 2; i++)
            mvc.perform(
                            post("/api/v1/reports/" + id + "/feedback")
                                    .header("X-ShapShan-Guest", "1")
                                    .contentType("application/json")
                                    .content("{\"category\":\"MISSING_INFORMATION\"}"))
                    .andExpect(status().isAccepted())
                    .andExpect(jsonPath("$.status").value("RECEIVED"));
        assertThat(db.queryForObject("SELECT count(*) FROM report_feedback", Integer.class))
                .isEqualTo(1);
        assertThat(research.report(id)).isEqualTo(before);
        mvc.perform(get("/api/v1/reports/" + id + "/feedback"))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(
                        post("/api/v1/reports/" + id + "/feedback")
                                .contentType("application/json")
                                .content("{\"category\":\"MISSING_INFORMATION\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidFeedbackAndMissingReportsFailExplicitly() throws Exception {
        UUID id = report();
        mvc.perform(
                        post("/api/v1/reports/" + id + "/feedback")
                                .header("X-ShapShan-Guest", "1")
                                .contentType("application/json")
                                .content("{\"category\":\"arbitrary text\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(
                        post("/api/v1/reports/" + UUID.randomUUID() + "/feedback")
                                .header("X-ShapShan-Guest", "1")
                                .contentType("application/json")
                                .content("{\"category\":\"BROKEN_SOURCE\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(
                        post("/api/v1/research")
                                .header("X-ShapShan-Guest", "1")
                                .contentType("application/json")
                                .content(
                                        "{\"contentId\":\""
                                                + UUID.randomUUID()
                                                + "\",\"enrich\":false}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void publicFeedbackCannotResetWithdrawOrChangeQuotaHistory() throws Exception {
        UUID id = report();
        int reservations = db.queryForObject("SELECT count(*) FROM ai_reservations", Integer.class);
        db.update(
                "INSERT INTO research_withdrawals(report_id,reason,created_at) VALUES"
                        + " (?,'Synthetic operator withdrawal',now())",
                id);
        mvc.perform(
                        post("/api/v1/reports/" + id + "/feedback")
                                .header("X-ShapShan-Guest", "1")
                                .contentType("application/json")
                                .content("{\"category\":\"BROKEN_SOURCE\"}"))
                .andExpect(status().isNotFound());
        assertThat(db.queryForObject("SELECT count(*) FROM ai_reservations", Integer.class))
                .isEqualTo(reservations);
    }
}
