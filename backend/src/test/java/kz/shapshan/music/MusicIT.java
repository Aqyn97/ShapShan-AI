package kz.shapshan.music;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import kz.shapshan.catalog.CatalogStore;
import kz.shapshan.integrations.Metadata;
import kz.shapshan.research.*;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;

import tools.jackson.databind.json.JsonMapper;

import java.time.*;
import java.util.*;
import java.util.concurrent.*;

@Testcontainers
@SpringBootTest(properties = "research.workers-enabled=false")
@ActiveProfiles("test")
class MusicIT {
    @Container
    static final PostgreSQLContainer DB = new PostgreSQLContainer("postgres:17.12-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", DB::getJdbcUrl);
        r.add("spring.datasource.username", DB::getUsername);
        r.add("spring.datasource.password", DB::getPassword);
    }

    @Autowired MusicStore music;
    @Autowired CatalogStore books;
    @Autowired ResearchStore research;
    @Autowired ResearchWorker worker;
    @Autowired AiQuota quota;
    @Autowired JdbcTemplate db;
    @MockitoBean ResearchAiProvider ai;
    MusicMetadata metadata;
    UUID content, book;

    @BeforeEach
    void setup() throws Exception {
        db.execute("TRUNCATE content_items,contributors CASCADE");
        var mock = mock(MusicHttpClient.class);
        var json = new JsonMapper();
        when(mock.get(any()))
                .thenAnswer(
                        call -> {
                            String path = call.getArgument(0).toString();
                            return json.readTree(
                                    MusicBrainzTest.fixture(
                                            path.contains("/release/666")
                                                    ? "release1"
                                                    : path.contains("/release/777")
                                                            ? "release2"
                                                            : "recording"));
                        });
        var props =
                new MusicProperties(
                        java.net.URI.create("https://musicbrainz.org/ws/2/"),
                        "Synthetic",
                        Duration.ofSeconds(1),
                        Duration.ofSeconds(5),
                        1048576);
        metadata = new MusicBrainz(mock, props).resolve(MusicBrainzTest.RECORDING);
        content = music.persist(metadata);
        book =
                books.persist(
                        new Metadata(
                                "OL1W", "Synthetic book", null, List.of(), null, Instant.now()));
    }

    @Test
    void concurrentResolutionIsUniqueAndKeepsRecordingCompositionAndCoverDistinct()
            throws Exception {
        try (var pool = Executors.newFixedThreadPool(20)) {
            var futures = new ArrayList<Future<UUID>>();
            for (int i = 0; i < 100; i++) futures.add(pool.submit(() -> music.persist(metadata)));
            for (var f : futures) assertThat(f.get(30, TimeUnit.SECONDS)).isEqualTo(content);
        }
        assertThat(
                        db.queryForObject(
                                "SELECT count(*) FROM content_items WHERE content_type='MUSIC'",
                                Integer.class))
                .isEqualTo(1);
        assertThat(music.find(content).works().getFirst().id())
                .isNotEqualTo(metadata.recordingId());
        assertThat(
                        db.queryForObject(
                                "SELECT count(*) FROM music_credits WHERE scope='RELEASE'",
                                Integer.class))
                .isEqualTo(1);
        assertThat(music.find(content).artistCredits().getFirst().joinPhrase())
                .isEqualTo(" feat. ");
    }

    @Test
    void factsOnlyPipelinePublishesScopedMusicWithoutCallingAi() {
        research.submit(content, false, "client");
        WorkerHarness.run(worker, research.acquire(UUID.randomUUID()).orElseThrow());
        var report = research.current(content);
        assertThat(report.contentType()).isEqualTo("MUSIC");
        assertThat(report.title()).isEqualTo("Fixture Song");
        assertThat(report.generationMode()).isEqualTo("FACTS_ONLY");
        assertThat(report.claims()).anyMatch(f -> f.field().startsWith("credit.WORK"));
        assertThat(research.submit(content, false, "client").reportId()).isEqualTo(report.id());
        verify(ai, never()).select(anyList(), anyString());
    }

    @Test
    void deterministicMusicSelectionIsEligibleAndUsesSharedLedger() {
        when(ai.enabled()).thenReturn(true);
        when(ai.select(anyList(), eq("MUSIC")))
                .thenAnswer(
                        c -> {
                            List<ResearchStore.Fact> allowed = c.getArgument(0);
                            return new ResearchAiProvider.Output(
                                    "{\"evidenceIds\":[\"" + allowed.getFirst().id() + "\"]}",
                                    100,
                                    10,
                                    110);
                        });
        research.submit(content, true, "client");
        WorkerHarness.run(worker, research.acquire(UUID.randomUUID()).orElseThrow());
        var r = research.current(content);
        assertThat(r.generationMode()).isEqualTo("AI_ORGANIZED");
        assertThat(r.contentType()).isEqualTo("MUSIC");
        assertThat(r.claims().getFirst().policy()).isEqualTo(MusicStore.POLICY);
        assertThat(db.queryForObject("SELECT count(*) FROM ai_reservations", Integer.class))
                .isEqualTo(1);
        assertThat(research.submit(content, true, "client").reportId()).isEqualTo(r.id());
        verify(ai, times(1)).select(anyList(), eq("MUSIC"));
    }

    @Test
    void bookEvidenceInMusicSelectionFallsBackWithoutForeignClaim() {
        when(ai.enabled()).thenReturn(true);
        UUID foreign =
                db.queryForObject(
                        "SELECT e.id FROM evidence_records e JOIN sources s ON s.id=e.source_id"
                                + " WHERE s.content_id=? LIMIT 1",
                        UUID.class,
                        book);
        when(ai.select(anyList(), eq("MUSIC")))
                .thenReturn(
                        new ResearchAiProvider.Output(
                                "{\"evidenceIds\":[\"" + foreign + "\"]}", 100, 10));
        research.submit(content, true, "client");
        WorkerHarness.run(worker, research.acquire(UUID.randomUUID()).orElseThrow());
        assertThat(research.current(content).generationMode()).isEqualTo("FACTS_ONLY");
        assertThat(research.current(content).claims().stream().map(ResearchStore.Fact::id))
                .doesNotContain(foreign);
    }

    @Test
    void crossCategorySourcesAndEditionLinksAreRejected() {
        assertThatThrownBy(
                        () ->
                                db.update(
                                        "INSERT INTO"
                                            + " sources(id,content_id,provider,external_id,url,retrieved_at,policy,content_type)"
                                            + " VALUES (?,?,'MUSICBRAINZ',? ,?,now(),?,'MUSIC')",
                                        UUID.randomUUID(),
                                        book,
                                        "recording:" + metadata.recordingId(),
                                        "https://musicbrainz.org/recording/"
                                                + metadata.recordingId(),
                                        MusicStore.POLICY))
                .isInstanceOf(org.springframework.dao.DataAccessException.class);
        assertThatThrownBy(
                        () ->
                                db.update(
                                        "INSERT INTO"
                                            + " book_editions(id,content_id,edition_id,title,retrieved_at)"
                                            + " VALUES (?,?,'OL9M','Wrong category',now())",
                                        UUID.randomUUID(),
                                        content))
                .isInstanceOf(org.springframework.dao.DataAccessException.class);
        assertThatThrownBy(
                        () ->
                                db.update(
                                        "UPDATE content_items SET"
                                            + " content_type='BOOK',recording_mbid=null,work_id='OL9W'"
                                            + " WHERE id=?",
                                        content))
                .isInstanceOf(org.springframework.dao.DataAccessException.class);
    }

    @Test
    void compositionCreditCannotBeReclassifiedAsRecordingCredit() {
        assertThatThrownBy(
                        () ->
                                db.update(
                                        "UPDATE music_credits SET"
                                                + " scope='RECORDING',recording_ref=?,work_ref=null"
                                                + " WHERE content_id=? AND scope='WORK'",
                                        metadata.recordingId(),
                                        content))
                .isInstanceOf(org.springframework.dao.DataAccessException.class);
    }

    @Test
    void sourceFromUnrelatedRecordingCannotBeAttached() {
        String other = UUID.randomUUID().toString();
        assertThatThrownBy(
                        () ->
                                db.update(
                                        "INSERT INTO"
                                            + " sources(id,content_id,provider,external_id,url,retrieved_at,policy,content_type)"
                                            + " VALUES (?,?,'MUSICBRAINZ',?,?,now(),?,'MUSIC')",
                                        UUID.randomUUID(),
                                        content,
                                        "recording:" + other,
                                        "https://musicbrainz.org/recording/" + other,
                                        MusicStore.POLICY))
                .isInstanceOf(org.springframework.dao.DataAccessException.class);
    }

    @Test
    void musicAndBookShareAcquisitionAndQuotaContention() throws Exception {
        research.submit(content, true, "music-client");
        research.submit(book, true, "book-client");
        var first = research.acquire(UUID.randomUUID()).orElseThrow();
        var second = research.acquire(UUID.randomUUID()).orElseThrow();
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(() -> quota.reserve(first, 4000));
            var b = pool.submit(() -> quota.reserve(second, 4000));
            assertThat((a.get() ? 1 : 0) + (b.get() ? 1 : 0)).isEqualTo(1);
        }
        assertThat(
                        db.queryForObject(
                                "SELECT count(*) FROM research_jobs WHERE state='FETCHING'",
                                Integer.class))
                .isEqualTo(2);
    }

    @Test
    void crossCategoryPublicationRollsBackAndSnapshotsCannotMix() {
        research.submit(content, false, "music-client");
        research.submit(book, false, "book-client");
        var l = research.acquire(UUID.randomUUID()).orElseThrow();
        research.stage(l, "VALIDATING");
        UUID other =
                db.queryForObject(
                        "SELECT e.id FROM evidence_records e JOIN sources s ON s.id=e.source_id"
                                + " WHERE s.content_id<>? LIMIT 1",
                        UUID.class,
                        l.contentId());
        assertThatThrownBy(() -> research.publish(l, List.of(other), "FACTS_ONLY", "invalid"))
                .isInstanceOf(org.springframework.dao.DataAccessException.class);
        assertThat(db.queryForObject("SELECT count(*) FROM research_reports", Integer.class))
                .isZero();
    }

    @Test
    void sameTitleAndCompositionDoNotMergeDistinctRecordingIdentities() throws Exception {
        var json = new JsonMapper();
        UUID other = UUID.fromString("22222222-2222-4222-8222-222222222222");
        var cover =
                json.readValue(
                        json.writeValueAsString(metadata)
                                .replace(metadata.recordingId().toString(), other.toString()),
                        MusicMetadata.class);
        UUID coverContent = music.persist(cover);
        assertThat(coverContent).isNotEqualTo(content);
        assertThat(music.persist(cover)).isEqualTo(coverContent);
        assertThat(music.find(coverContent).title()).isEqualTo(music.find(content).title());
        assertThat(music.find(coverContent).works().getFirst().id())
                .isEqualTo(music.find(content).works().getFirst().id());
        assertThat(
                        db.queryForObject(
                                "SELECT count(*) FROM content_items WHERE content_type='MUSIC'",
                                Integer.class))
                .isEqualTo(2);
    }
}
