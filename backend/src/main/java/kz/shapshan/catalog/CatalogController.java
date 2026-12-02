package kz.shapshan.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import kz.shapshan.evidence.SourceRecord;
import kz.shapshan.integrations.OpenLibrary;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final OpenLibrary provider;
    private final CatalogStore store;
    private final ContentCatalog catalog;

    public CatalogController(OpenLibrary provider, CatalogStore store, ContentCatalog catalog) {
        this.provider = provider;
        this.store = store;
        this.catalog = catalog;
    }

    public record ResolveRequest(
            @NotNull @Pattern(regexp = "OL[0-9]{1,15}W") String workId,
            @Pattern(regexp = "OL[0-9]{1,15}M") String editionId) {}

    public record Resolution(UUID id) {}

    @PostMapping("/catalog/books/resolve")
    public ResponseEntity<Resolution> resolve(@Valid @RequestBody ResolveRequest request) {
        var metadata = provider.resolve(request.workId(), request.editionId());
        UUID id = store.persist(metadata);
        org.slf4j.LoggerFactory.getLogger(CatalogController.class)
                .info("event=book_resolved content_id={} work_id={}", id, request.workId());
        return ResponseEntity.ok()
                .location(URI.create("/api/v1/content/" + id))
                .cacheControl(CacheControl.noStore())
                .body(new Resolution(id));
    }

    @GetMapping("/content/{id}")
    public ContentDetails content(@PathVariable UUID id) {
        return catalog.find(id);
    }

    @GetMapping("/content/{id}/sources")
    public List<SourceRecord> sources(@PathVariable UUID id) {
        return store.sources(id);
    }
}
