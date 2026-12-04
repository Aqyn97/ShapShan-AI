package kz.shapshan.release;

import kz.shapshan.catalog.CatalogStore;
import kz.shapshan.integrations.Metadata;
import kz.shapshan.music.*;
import kz.shapshan.research.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.ObjectMapper;

import java.util.*;

/** Explicit opt-in import of two reviewed public snapshots, never an owner's database dump. */
@Component
@RestController
@RequestMapping("/api/v1/demo")
public class DemoCatalog implements CommandLineRunner {
    public record Example(
            UUID reportId,
            UUID contentId,
            String title,
            String contentType,
            java.time.Instant createdAt,
            String disclosure) {}

    private final boolean enabled;
    private final CatalogStore books;
    private final MusicStore music;
    private final ResearchStore research;
    private final ContextLibrary contexts;
    private final JdbcTemplate db;
    private final ObjectMapper json;

    public DemoCatalog(
            @Value("${release.demo-seed-enabled:false}") boolean enabled,
            CatalogStore books,
            MusicStore music,
            ResearchStore research,
            ContextLibrary contexts,
            JdbcTemplate db,
            ObjectMapper json) {
        this.enabled = enabled;
        this.books = books;
        this.music = music;
        this.research = research;
        this.contexts = contexts;
        this.db = db;
        this.json = json;
    }

    private <T> T read(String name, Class<T> type) throws java.io.IOException {
        try (var in = new ClassPathResource("release/" + name + ".json").getInputStream()) {
            return json.readValue(in.readAllBytes(), type);
        }
    }

    public void run(String... args) throws Exception {
        if (!enabled) return;
        Metadata book = read("demo-book", Metadata.class);
        MusicMetadata raw = read("demo-music", MusicMetadata.class);
        if (!book.workId().equals("OL45804W")
                || !raw.recordingId().toString().equals("e83bc6ba-eff9-412c-8c11-5153672f25e7"))
            throw new IllegalStateException("Unreviewed demo identity");
        var sources =
                raw.sources().stream()
                        .map(
                                s -> {
                                    var fields = new LinkedHashMap<>(s.fields());
                                    fields.replaceAll(
                                            (field, value) ->
                                                    field.startsWith("credit.")
                                                            ? json.convertValue(
                                                                    value,
                                                                    MusicMetadata.Credit.class)
                                                            : value);
                                    return new MusicMetadata.Source(
                                            s.entityType(), s.entityId(), s.retrievedAt(), fields);
                                })
                        .toList();
        var recording =
                new MusicMetadata(
                        raw.recordingId(),
                        raw.title(),
                        raw.durationMs(),
                        raw.disambiguation(),
                        raw.artistCredits(),
                        raw.works(),
                        raw.releases(),
                        raw.credits(),
                        raw.coverage(),
                        sources,
                        raw.retrievedAt());
        for (UUID content : List.of(books.persist(book), music.persist(recording))) {
            contexts.enrich(content);
            var ticket = research.submit(content, false, "reviewed-release-seed");
            UUID report = ticket.reportId();
            for (int i = 0; report == null && i < 120; i++) {
                var job = research.job(ticket.jobId());
                if (job.state().equals("FAILED"))
                    throw new IllegalStateException("Demo report preparation failed");
                report = job.reportId();
                if (report == null) Thread.sleep(250);
            }
            if (report == null)
                throw new IllegalStateException("Demo report preparation timed out");
            db.update(
                    "INSERT INTO demo_reports(report_id,manifest_version) VALUES (?,1) ON CONFLICT"
                            + " DO NOTHING",
                    report);
        }
    }

    @GetMapping("/reports")
    public List<Example> examples() {
        return db
                .queryForList(
                        "SELECT d.report_id FROM demo_reports d JOIN research_reports r ON"
                                + " r.id=d.report_id WHERE NOT EXISTS(SELECT 1 FROM"
                                + " research_withdrawals w WHERE w.report_id=r.id) ORDER BY"
                                + " r.content_id",
                        UUID.class)
                .stream()
                .map(
                        id -> {
                            var r = research.report(id);
                            return new Example(
                                    r.id(),
                                    r.contentId(),
                                    r.title(),
                                    r.contentType(),
                                    r.createdAt(),
                                    "Previously retrieved demonstration; original source dates"
                                            + " retained. Opening this report makes no inference"
                                            + " request.");
                        })
                .toList();
    }
}
