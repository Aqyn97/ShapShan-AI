package kz.shapshan.music;

import static org.assertj.core.api.Assertions.*;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.*;

@Testcontainers
class UpgradeIT {
    @Container
    static final PostgreSQLContainer DB = new PostgreSQLContainer("postgres:17.12-alpine");

    DriverManagerDataSource source;
    JdbcTemplate db;
    String schema;

    @BeforeEach
    void setup() {
        schema = "upgrade_" + UUID.randomUUID().toString().replace("-", "");
        source =
                new DriverManagerDataSource(
                        DB.getJdbcUrl()
                                + (DB.getJdbcUrl().contains("?") ? "&" : "?")
                                + "currentSchema="
                                + schema,
                        DB.getUsername(),
                        DB.getPassword());
        db = new JdbcTemplate(source);
    }

    void migrate(String target) {
        Flyway.configure()
                .dataSource(source)
                .schemas(schema)
                .defaultSchema(schema)
                .locations("classpath:db/migration")
                .target(target)
                .load()
                .migrate();
    }

    @Test
    void emptyDatabaseMigratesToLatest() {
        migrate("latest");
        assertThat(
                        db.queryForObject(
                                "SELECT count(*) FROM flyway_schema_history WHERE success AND"
                                        + " type='SQL'",
                                Integer.class))
                .isEqualTo(3);
    }

    @Test
    void actualV1SchemaPreservesBookEditionAndSourceIdentities() {
        migrate("1");
        UUID book = seedBook();
        UUID edition = UUID.randomUUID();
        db.update(
                "INSERT INTO book_editions(id,content_id,edition_id,title,retrieved_at) VALUES"
                        + " (?,?,'OL2M','Synthetic edition',now())",
                edition,
                book);
        migrate("latest");
        assertThat(
                        db.queryForObject(
                                "SELECT content_id FROM book_editions WHERE id=?",
                                UUID.class,
                                edition))
                .isEqualTo(book);
        assertThat(
                        db.queryForObject(
                                "SELECT content_type FROM content_items WHERE id=?",
                                String.class,
                                book))
                .isEqualTo("BOOK");
    }

    @Test
    void v2ReportsJobsClaimsAndReservationsAreByteIdenticalAfterUpgrade() {
        migrate("2");
        UUID book = seedBook(),
                sourceId = UUID.randomUUID(),
                evidence = UUID.randomUUID(),
                snapshot = UUID.randomUUID(),
                job = UUID.randomUUID(),
                report = UUID.randomUUID();
        db.update(
                "INSERT INTO sources VALUES"
                    + " (?,?,'OPEN_LIBRARY','OL1W','https://openlibrary.org/works/OL1W',now(),'OL_FACTUAL_METADATA_2026_11_29')",
                sourceId,
                book);
        db.update(
                "INSERT INTO evidence_records(id,source_id,field,value,evidence_type) VALUES"
                        + " (?,?,'title','\"Synthetic book\"'::jsonb,'SOURCE_SUPPORTED_METADATA')",
                evidence,
                sourceId);
        db.update(
                "INSERT INTO research_snapshots VALUES (?,?,?,now())",
                snapshot,
                book,
                "a".repeat(64));
        db.update(
                "INSERT INTO research_snapshot_evidence VALUES"
                    + " (?,?,?,'https://openlibrary.org/works/OL1W','title','\"Synthetic"
                    + " book\"'::jsonb,'OL_FACTUAL_METADATA_2026_11_29',now(),'BIBLIOGRAPHIC',false,true)",
                snapshot,
                book,
                evidence);
        db.update(
                "INSERT INTO"
                    + " research_jobs(id,content_id,snapshot_id,request_key,mode,state,created_at,updated_at,next_attempt_at,client_hash)"
                    + " VALUES"
                    + " (?,?,?,'existing-key','ENRICH','COMPLETED',now(),now(),now(),'synthetic-client-hash')",
                job,
                book,
                snapshot);
        db.update(
                "INSERT INTO research_reports VALUES"
                        + " (?,?,?,?,1,'FACTS_ONLY','1','3','1',null,now(),'Synthetic migration"
                        + " fixture')",
                report,
                book,
                snapshot,
                job);
        db.update(
                "INSERT INTO research_claims VALUES (?,?,?,0,?)", report, book, snapshot, evidence);
        db.update("INSERT INTO research_current VALUES (?,?)", book, report);
        db.update("INSERT INTO ai_reservations VALUES (?,now(),'SUCCEEDED',4000,100,10)", job);
        Map<String, String> before = digests();
        migrate("latest");
        assertThat(digests()).isEqualTo(before);
        assertThat(
                        db.queryForObject(
                                "SELECT report_id FROM research_current WHERE content_id=?",
                                UUID.class,
                                book))
                .isEqualTo(report);
        assertThat(
                        db.queryForObject(
                                "SELECT work_id FROM content_items WHERE id=?", String.class, book))
                .isEqualTo("OL1W");
    }

    UUID seedBook() {
        UUID id = UUID.randomUUID();
        db.update("INSERT INTO content_items VALUES (?,'OL1W','Synthetic book',null,now())", id);
        return id;
    }

    Map<String, String> digests() {
        var result = new TreeMap<String, String>();
        for (String table :
                List.of(
                        "research_snapshots",
                        "research_snapshot_evidence",
                        "research_jobs",
                        "research_reports",
                        "research_claims",
                        "research_current",
                        "ai_reservations",
                        "evidence_records"))
            result.put(
                    table,
                    db.queryForObject(
                            "SELECT md5(string_agg(row_to_json(t)::text,'' ORDER BY"
                                    + " row_to_json(t)::text)) FROM "
                                    + table
                                    + " t",
                            String.class));
        return result;
    }
}
