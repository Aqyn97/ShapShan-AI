package kz.shapshan.music;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class MusicController {
    private final MusicBrainz provider;
    private final MusicStore store;

    public MusicController(MusicBrainz provider, MusicStore store) {
        this.provider = provider;
        this.store = store;
    }

    public record ResolveRequest(
            @NotBlank
                    @Pattern(
                            regexp =
                                    "(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
                    String recordingId) {}

    public record Resolution(UUID id) {}

    @GetMapping("/music/search")
    public MusicSearchResult search(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String artist,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return provider.search(new MusicQuery(q, artist, page, size));
    }

    @PostMapping("/catalog/music/resolve")
    public ResponseEntity<Resolution> resolve(@Valid @RequestBody ResolveRequest request) {
        var metadata = provider.resolve(request.recordingId());
        UUID id = store.persist(metadata);
        return ResponseEntity.ok()
                .location(URI.create("/api/v1/content/" + id))
                .body(new Resolution(id));
    }
}
