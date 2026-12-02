package kz.shapshan.catalog;

import kz.shapshan.music.MusicStore;
import kz.shapshan.shared.ApiFailure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ContentCatalog {
    private final JdbcTemplate db;
    private final CatalogStore books;
    private final MusicStore music;

    public ContentCatalog(JdbcTemplate db, CatalogStore books, MusicStore music) {
        this.db = db;
        this.books = books;
        this.music = music;
    }

    @Transactional(readOnly = true)
    public ContentDetails find(UUID id) {
        var types =
                db.queryForList(
                        "SELECT content_type FROM content_items WHERE id=?", String.class, id);
        if (types.isEmpty()) throw new ApiFailure(404, "Content not found. Select a result first.");
        return types.getFirst().equals("BOOK") ? books.find(id) : music.find(id);
    }
}
