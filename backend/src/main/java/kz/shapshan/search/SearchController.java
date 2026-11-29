package kz.shapshan.search;

import kz.shapshan.integrations.OpenLibrary;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/search")
public class SearchController {
    private final OpenLibrary provider;

    public SearchController(OpenLibrary provider) {
        this.provider = provider;
    }

    @GetMapping
    public SearchResult search(
            @RequestParam String q,
            @RequestParam(defaultValue = "TITLE") SearchRequest.Mode mode,
            @RequestParam(required = false) String author,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return provider.search(new SearchRequest(mode, q, author, page, size));
    }
}
