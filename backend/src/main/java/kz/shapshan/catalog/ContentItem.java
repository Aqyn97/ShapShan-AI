package kz.shapshan.catalog;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** Read mapping; atomic canonical inserts use JDBC to express PostgreSQL ON CONFLICT. */
@Entity
@Table(name = "content_items")
class ContentItem {
    @Id private UUID id;

    @Column(name = "work_id", nullable = false, length = 40)
    private String workId;

    @Column(nullable = false, length = 1000)
    private String title;

    @Column(name = "first_publication", length = 200)
    private String firstPublication;

    @Column(name = "retrieved_at", nullable = false)
    private Instant retrievedAt;

    protected ContentItem() {}

    UUID id() {
        return id;
    }

    String workId() {
        return workId;
    }

    String title() {
        return title;
    }

    String firstPublication() {
        return firstPublication;
    }

    Instant retrievedAt() {
        return retrievedAt;
    }
}
