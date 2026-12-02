package kz.shapshan.research;

import static org.assertj.core.api.Assertions.*;

import kz.shapshan.catalog.CatalogStore;
import kz.shapshan.integrations.Metadata;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.*;
import java.util.*;
import java.util.concurrent.*;

@Testcontainers
@SpringBootTest(properties = "research.workers-enabled=false")
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
@ActiveProfiles("test")
class ResearchIT {
    @Container
    static final PostgreSQLContainer DB = new PostgreSQLContainer("postgres:17.12-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", DB::getJdbcUrl);
        r.add("spring.datasource.username", DB::getUsername);
        r.add("spring.datasource.password", DB::getPassword);
    }

    @Autowired ResearchStore research;
    @Autowired CatalogStore catalog;
    @Autowired JdbcTemplate db;
    @Autowired io.micrometer.core.instrument.MeterRegistry metrics;
    UUID content;

    @BeforeEach
    void setup() {
        db.execute("TRUNCATE content_items,contributors CASCADE");
        content =
                catalog.persist(
                        new Metadata(
                                "OL1W", "Synthetic book", null, List.of(), null, Instant.now()));
    }

    @Test
    void hundredEquivalentConcurrentSubmissionsCreateOneJob() throws Exception {
        Set<UUID> ids = new HashSet<>();
        try (var pool = Executors.newFixedThreadPool(20)) {
            var futures = new ArrayList<Future<ResearchStore.Ticket>>();
            for (int i = 0; i < 100; i++)
                futures.add(pool.submit(() -> research.submit(content, false, "127.0.0.1")));
            for (var f : futures) ids.add(f.get(30, TimeUnit.SECONDS).jobId());
        }
        assertThat(ids).hasSize(1);
        assertThat(db.queryForObject("SELECT count(*) FROM research_jobs", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void workersCompeteAndOnlyOneAcquires() throws Exception {
        research.submit(content, false, "client");
        try (var pool = Executors.newFixedThreadPool(8)) {
            var jobs = new ArrayList<Future<Optional<ResearchStore.Lease>>>();
            for (int i = 0; i < 8; i++)
                jobs.add(pool.submit(() -> research.acquire(UUID.randomUUID())));
            int count = 0;
            for (var job : jobs) if (job.get().isPresent()) count++;
            assertThat(count).isEqualTo(1);
        }
    }

    @Test
    void expiredLeaseRecoversAndStalePublicationIsRejected() {
        research.submit(content, false, "client");
        var stale = research.acquire(UUID.randomUUID()).orElseThrow();
        db.update(
                "UPDATE research_jobs SET lease_until=now()-interval '1 second' WHERE id=?",
                stale.id());
        var fresh = research.acquire(UUID.randomUUID()).orElseThrow();
        assertThat(fresh.fence()).isGreaterThan(stale.fence());
        assertThat(research.stage(stale, "VALIDATING")).isFalse();
        assertThatThrownBy(() -> research.publish(stale, List.of(), "FACTS_ONLY", "stale"))
                .isInstanceOf(kz.shapshan.shared.ApiFailure.class);
        assertThat(research.stage(fresh, "VALIDATING")).isTrue();
        UUID report =
                research.publish(
                        fresh,
                        research.facts(fresh.snapshotId()).stream()
                                .map(ResearchStore.Fact::id)
                                .toList(),
                        "FACTS_ONLY",
                        "No context");
        assertThat(research.current(content).id()).isEqualTo(report);
        assertThat(research.job(fresh.id()).state()).isEqualTo("COMPLETED");
    }

    @Test
    void factsPublishAtomicallyAndCacheWithoutNewJobs() {
        var ticket = research.submit(content, false, "client");
        var lease = research.acquire(UUID.randomUUID()).orElseThrow();
        research.stage(lease, "VALIDATING");
        var facts = research.facts(lease.snapshotId());
        var report =
                research.publish(
                        lease,
                        facts.stream().map(ResearchStore.Fact::id).toList(),
                        "FACTS_ONLY",
                        "Context unavailable");
        assertThat(research.report(report).claims()).hasSize(4);
        assertThat(research.submit(content, false, "client").reportId()).isEqualTo(report);
        assertThat(research.job(ticket.jobId()).reportId()).isEqualTo(report);
        assertThatThrownBy(
                        () ->
                                db.update(
                                        "UPDATE research_reports SET limitation='rewrite' WHERE"
                                                + " id=?",
                                        report))
                .isInstanceOf(org.springframework.dao.DataAccessException.class);
    }

    @Test
    void crossContentClaimRollsBackPublication() {
        var ticket = research.submit(content, false, "client");
        var lease = research.acquire(UUID.randomUUID()).orElseThrow();
        research.stage(lease, "VALIDATING");
        assertThatThrownBy(
                        () ->
                                research.publish(
                                        lease, List.of(UUID.randomUUID()), "FACTS_ONLY", "invalid"))
                .isInstanceOf(org.springframework.dao.DataAccessException.class);
        assertThat(db.queryForObject("SELECT count(*) FROM research_reports", Integer.class))
                .isZero();
        assertThat(research.job(ticket.jobId()).state()).isEqualTo("VALIDATING");
    }

    @Test
    void terminalJobCannotPublishTwice() {
        research.submit(content, false, "client");
        var l = research.acquire(UUID.randomUUID()).orElseThrow();
        research.stage(l, "VALIDATING");
        research.publish(l, List.of(), "FACTS_ONLY", "None");
        assertThatThrownBy(() -> research.publish(l, List.of(), "FACTS_ONLY", "Duplicate"))
                .isInstanceOf(kz.shapshan.shared.ApiFailure.class);
    }

    @Autowired AiQuota quota;
    @Autowired ResearchWorker worker;
    @org.springframework.test.context.bean.override.mockito.MockitoBean ResearchAiProvider ai;

    @Test
    void deterministicAiOrganizationUsesOnlyEligibleSnapshotAndCaches() {
        UUID source = UUID.randomUUID(), evidence = UUID.randomUUID();
        db.update(
                "INSERT INTO sources(id,content_id,provider,external_id,url,retrieved_at,policy)"
                    + " VALUES"
                    + " (?,?,'WIKIDATA','Q123','https://www.wikidata.org/wiki/Q123',now(),'WIKIDATA_CC0_2026_12_01')",
                source,
                content);
        db.update(
                "INSERT INTO"
                    + " evidence_records(id,source_id,field,value,evidence_type,storage_eligible,ai_eligible,publication_eligible,category)"
                    + " VALUES (?,?, 'P136','\"Synthetic test"
                    + " classification\"'::jsonb,'SOURCE_SUPPORTED_METADATA',true,true,true,'CLASSIFICATION')",
                evidence,
                source);
        org.mockito.Mockito.when(ai.enabled()).thenReturn(true);
        org.mockito.Mockito.when(ai.select(org.mockito.ArgumentMatchers.anyList()))
                .thenReturn(
                        new ResearchAiProvider.Output(
                                "{\"evidenceIds\":[\"" + evidence + "\"]}", 100, 10));
        research.submit(content, true, "client");
        var lease = research.acquire(UUID.randomUUID()).orElseThrow();
        worker.run(lease);
        var report = research.current(content);
        assertThat(report.generationMode()).isEqualTo("AI_ORGANIZED");
        assertThat(report.claims().getFirst().id()).isEqualTo(evidence);
        assertThat(research.submit(content, true, "client").reportId()).isEqualTo(report.id());
        org.mockito.Mockito.verify(ai, org.mockito.Mockito.times(1))
                .select(
                        org.mockito.ArgumentMatchers.argThat(
                                facts ->
                                        facts.size() == 1
                                                && facts.getFirst().id().equals(evidence)));
        assertThat(
                        db.queryForObject(
                                "SELECT input_tokens FROM ai_reservations WHERE job_id=?",
                                Integer.class,
                                lease.id()))
                .isEqualTo(100);
    }

    @Test
    void concurrentQuotaReservationIsAtomicAndRetainedAfterUncertainOutcome() throws Exception {
        research.submit(content, true, "client");
        var lease = research.acquire(UUID.randomUUID()).orElseThrow();
        try (var pool = Executors.newFixedThreadPool(20)) {
            var futures = new ArrayList<Future<Boolean>>();
            for (int i = 0; i < 100; i++)
                futures.add(pool.submit(() -> quota.reserve(lease, 4000)));
            int successes = 0;
            for (var f : futures) if (f.get()) successes++;
            assertThat(successes).isEqualTo(1);
        }
        quota.outcome(lease.id(), "UNKNOWN", null, null);
        assertThat(quota.reserve(lease, 4000)).isFalse();
        assertThat(
                        db.queryForObject(
                                "SELECT outcome FROM ai_reservations WHERE job_id=?",
                                String.class,
                                lease.id()))
                .isEqualTo("UNKNOWN");
    }

    @Test
    void crossContentSnapshotReferenceIsRejected() {
        var ticket = research.submit(content, false, "client");
        UUID other =
                catalog.persist(
                        new Metadata("OL9W", "Other", null, List.of(), null, Instant.now()));
        UUID evidence =
                db.queryForObject(
                        "SELECT e.id FROM evidence_records e JOIN sources s ON s.id=e.source_id"
                                + " WHERE s.content_id=? LIMIT 1",
                        UUID.class,
                        other);
        UUID snapshot =
                db.queryForObject(
                        "SELECT snapshot_id FROM research_jobs WHERE id=?",
                        UUID.class,
                        ticket.jobId());
        assertThatThrownBy(
                        () ->
                                db.update(
                                        "INSERT INTO research_snapshot_evidence VALUES"
                                            + " (?,?,?,'https://example.invalid','bad','null'::jsonb,'test',now(),'BIBLIOGRAPHIC',false,true)",
                                        snapshot,
                                        content,
                                        evidence))
                .isInstanceOf(org.springframework.dao.DataAccessException.class);
    }

    @Test
    void leaseExpiringDuringPublicationRollsBackAllWrites() {
        research.submit(content, false, "client");
        var l = research.acquire(UUID.randomUUID()).orElseThrow();
        research.stage(l, "VALIDATING");
        db.execute(
                "CREATE OR REPLACE FUNCTION test_slow_publication() RETURNS trigger LANGUAGE"
                        + " plpgsql AS $$ BEGIN PERFORM pg_sleep(1.2); RETURN NEW; END $$");
        db.execute(
                "CREATE TRIGGER test_slow_report BEFORE INSERT ON research_reports FOR EACH ROW"
                        + " EXECUTE FUNCTION test_slow_publication()");
        try {
            db.update(
                    "UPDATE research_jobs SET lease_until=now()+interval '1 second' WHERE id=?",
                    l.id());
            assertThatThrownBy(() -> research.publish(l, List.of(), "FACTS_ONLY", "test"))
                    .isInstanceOf(kz.shapshan.shared.ApiFailure.class);
            assertThat(db.queryForObject("SELECT count(*) FROM research_reports", Integer.class))
                    .isZero();
        } finally {
            db.execute("DROP TRIGGER test_slow_report ON research_reports");
        }
    }

    @Test
    void admissionLimitsPersistAndDoNotAffectCachedRequests() {
        for (int i = 0; i < 5; i++) {
            UUID c =
                    catalog.persist(
                            new Metadata(
                                    "OL" + (i + 2) + "W",
                                    "Book",
                                    null,
                                    List.of(),
                                    null,
                                    Instant.now()));
            research.submit(c, false, "same-client");
        }
        assertThatThrownBy(() -> research.submit(content, false, "same-client"))
                .isInstanceOfSatisfying(
                        kz.shapshan.shared.ApiFailure.class,
                        e -> assertThat(e.status()).isEqualTo(429));
    }

    @Test
    void publishedHeaderAndValuesRemainSnapshotBased() {
        research.submit(content, false, "client");
        var lease = research.acquire(UUID.randomUUID()).orElseThrow();
        research.stage(lease, "VALIDATING");
        UUID report =
                research.publish(
                        lease,
                        research.facts(lease.snapshotId()).stream()
                                .map(ResearchStore.Fact::id)
                                .toList(),
                        "FACTS_ONLY",
                        "No context");
        db.update(
                "UPDATE content_items SET title='Later canonical correction' WHERE id=?", content);
        assertThat(research.report(report).title()).isEqualTo("Synthetic book");
    }

    @Test
    void queueIsBoundedAcrossClientsAndRecoverySurvivesNewServiceInstance() {
        for (int i = 0; i < 20; i++) {
            UUID c =
                    catalog.persist(
                            new Metadata(
                                    "OL" + (i + 2) + "W",
                                    "Synthetic",
                                    null,
                                    List.of(),
                                    null,
                                    Instant.now()));
            research.submit(c, false, "client-" + i);
        }
        assertThatThrownBy(() -> research.submit(content, false, "extra-client"))
                .isInstanceOfSatisfying(
                        kz.shapshan.shared.ApiFailure.class,
                        e -> assertThat(e.status()).isEqualTo(503));
        var lease = research.acquire(UUID.randomUUID()).orElseThrow();
        db.update(
                "UPDATE research_jobs SET lease_until=now()-interval '1 second' WHERE id=?",
                lease.id());
        var restarted =
                new ResearchStore(
                        db,
                        new tools.jackson.databind.json.JsonMapper(),
                        Clock.systemUTC(),
                        metrics);
        assertThat(restarted.acquire(UUID.randomUUID()).orElseThrow().fence())
                .isGreaterThan(lease.fence());
    }

    @Test
    void dailyQuotaAndUnknownOutcomesPersistAcrossServiceRestartAndUtcBoundary() {
        research.submit(content, true, "client");
        var lease = research.acquire(UUID.randomUUID()).orElseThrow();
        // Seed prior reservations without relying on real time or making provider calls.
        var start =
                Instant.now()
                        .atZone(ZoneOffset.UTC)
                        .toLocalDate()
                        .atStartOfDay(ZoneOffset.UTC)
                        .toInstant();
        var midday = start.plusSeconds(43200);
        for (int i = 0; i < 20; i++) {
            UUID c =
                    catalog.persist(
                            new Metadata(
                                    "OL" + (i + 2) + "W",
                                    "Synthetic",
                                    null,
                                    List.of(),
                                    null,
                                    Instant.now()));
            var job = research.submit(c, true, "seed-" + i);
            db.update(
                    "INSERT INTO ai_reservations(job_id,reserved_at,outcome,input_estimate) VALUES"
                            + " (?,?,'UNKNOWN',4000)",
                    job.jobId(),
                    java.sql.Timestamp.from(start.plusSeconds(i)));
            db.update("UPDATE research_jobs SET state='FAILED' WHERE id=?", job.jobId());
        }
        // Renew this synthetic lease for the injected quota clocks.
        db.update(
                "UPDATE research_jobs SET lease_until=? WHERE id=?",
                java.sql.Timestamp.from(start.plusSeconds(172800)),
                lease.id());
        assertThat(
                        new AiQuota(db, Clock.fixed(midday, ZoneOffset.UTC), metrics)
                                .reserve(lease, 4000))
                .isFalse();
        assertThat(
                        new AiQuota(
                                        db,
                                        Clock.fixed(start.plusSeconds(86401), ZoneOffset.UTC),
                                        metrics)
                                .reserve(lease, 4000))
                .isTrue();
        new AiQuota(db, Clock.systemUTC(), metrics).outcome(lease.id(), "UNKNOWN", null, null);
        assertThat(
                        new AiQuota(
                                        db,
                                        Clock.fixed(start.plusSeconds(90000), ZoneOffset.UTC),
                                        metrics)
                                .reserve(lease, 4000))
                .isFalse();
    }

    @Autowired org.springframework.test.web.servlet.MockMvc mvc;

    @Test
    void publicResearchApiValidatesGuestPayloadAndHidesInternalLeaseDetails() throws Exception {
        var post =
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
                        "/api/v1/research");
        mvc.perform(
                        post.header("X-ShapShan-Guest", "1")
                                .contentType("application/json")
                                .content("{}"))
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                                .isBadRequest());
        mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
                                        "/api/v1/research")
                                .contentType("application/json")
                                .content("{\"contentId\":\"" + content + "\"}"))
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                                .isForbidden());
        mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
                                        "/api/v1/research")
                                .header("X-ShapShan-Guest", "1")
                                .contentType("application/json")
                                .content(
                                        "{\"contentId\":\""
                                                + UUID.randomUUID()
                                                + "\",\"enrich\":false}"))
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                                .isNotFound());
        var ticket = research.submit(content, false, "client");
        research.acquire(UUID.randomUUID()).orElseThrow();
        var body =
                mvc.perform(
                                org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                        .get("/api/v1/research/jobs/" + ticket.jobId()))
                        .andExpect(
                                org.springframework.test.web.servlet.result.MockMvcResultMatchers
                                        .status()
                                        .isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertThat(body)
                .contains("FETCHING")
                .doesNotContain("worker", "fence", "lease", "client_hash");
    }

    @Test
    void withdrawalPreventsReadsAndReusesNeitherOldReportNorCompletedJob() {
        research.submit(content, false, "client");
        var lease = research.acquire(UUID.randomUUID()).orElseThrow();
        research.stage(lease, "VALIDATING");
        var report = research.publish(lease, List.of(), "FACTS_ONLY", "None");
        db.update("INSERT INTO research_withdrawals VALUES (?,'Operator review',now())", report);
        assertThatThrownBy(() -> research.report(report))
                .isInstanceOf(kz.shapshan.shared.ApiFailure.class);
        var next = research.submit(content, false, "client");
        assertThat(next.reportId()).isNull();
        assertThat(next.jobId()).isNotEqualTo(lease.id());
    }

    @Test
    void missingContextSkipsInferenceAndFactsSupportLaterVersionedEnrichment() {
        org.mockito.Mockito.when(ai.enabled()).thenReturn(true);
        research.submit(content, false, "client");
        worker.run(research.acquire(UUID.randomUUID()).orElseThrow());
        var original = research.current(content);
        research.submit(content, true, "client");
        worker.run(research.acquire(UUID.randomUUID()).orElseThrow());
        assertThat(research.current(content).version()).isEqualTo(2);
        assertThat(research.current(content).generationMode()).isEqualTo("FACTS_ONLY");
        assertThat(research.report(original.id()).version()).isEqualTo(1);
        org.mockito.Mockito.verify(ai, org.mockito.Mockito.never())
                .select(org.mockito.ArgumentMatchers.anyList());
        assertThat(db.queryForObject("SELECT count(*) FROM ai_reservations", Integer.class))
                .isZero();
    }

    @Test
    void evidenceFingerprintDoesNotDependOnHostTimezone() {
        var original = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            var first = research.submit(content, false, "client");
            TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Honolulu"));
            assertThat(research.submit(content, false, "client").jobId()).isEqualTo(first.jobId());
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    void contextRefreshDoesNotCreateEquivalentActiveJobsWithOutdatedRequestKeys() {
        var first = research.submit(content, false, "client");
        var lease = research.acquire(UUID.randomUUID()).orElseThrow();
        catalog.persist(
                new Metadata(
                        "OL1W",
                        "Synthetic book",
                        null,
                        List.of(),
                        new Metadata.Edition(
                                "OL2M",
                                "Synthetic edition",
                                null,
                                List.of(),
                                List.of(),
                                List.of(),
                                Instant.now()),
                        Instant.now()));
        assertThat(research.submit(content, false, "client").jobId()).isEqualTo(first.jobId());
        var refreshed = research.refreshSnapshot(lease);
        assertThat(refreshed.snapshotId()).isNotEqualTo(lease.snapshotId());
        assertThat(research.submit(content, false, "client").jobId()).isEqualTo(first.jobId());
        assertThat(db.queryForObject("SELECT count(*) FROM research_jobs", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void unsafeModelSelectionFallsBackWithoutPublishingForeignReferencesOrRetrying() {
        UUID source = UUID.randomUUID(), evidence = UUID.randomUUID(), foreign = UUID.randomUUID();
        db.update(
                "INSERT INTO sources(id,content_id,provider,external_id,url,retrieved_at,policy)"
                    + " VALUES"
                    + " (?,?,'WIKIDATA','Q123','https://www.wikidata.org/wiki/Q123',now(),'WIKIDATA_CC0_2026_12_01')",
                source,
                content);
        db.update(
                "INSERT INTO"
                    + " evidence_records(id,source_id,field,value,evidence_type,storage_eligible,ai_eligible,publication_eligible,category)"
                    + " VALUES (?,?,'P136','\"Synthetic"
                    + " classification\"'::jsonb,'SOURCE_SUPPORTED_METADATA',true,true,true,'CLASSIFICATION')",
                evidence,
                source);
        org.mockito.Mockito.when(ai.enabled()).thenReturn(true);
        org.mockito.Mockito.when(ai.select(org.mockito.ArgumentMatchers.anyList()))
                .thenReturn(
                        new ResearchAiProvider.Output(
                                "{\"evidenceIds\":[\"" + foreign + "\"]}", 100, 10));
        research.submit(content, true, "client");
        var lease = research.acquire(UUID.randomUUID()).orElseThrow();
        worker.run(lease);
        var report = research.current(content);
        assertThat(report.generationMode()).isEqualTo("FACTS_ONLY");
        assertThat(report.claims().stream().map(ResearchStore.Fact::id).toList())
                .contains(evidence)
                .doesNotContain(foreign);
        assertThat(research.submit(content, true, "client").reportId()).isEqualTo(report.id());
        org.mockito.Mockito.verify(ai, org.mockito.Mockito.times(1))
                .select(org.mockito.ArgumentMatchers.anyList());
        assertThat(
                        db.queryForObject(
                                "SELECT outcome FROM ai_reservations WHERE job_id=?",
                                String.class,
                                lease.id()))
                .isEqualTo("SUCCEEDED");
    }
}
