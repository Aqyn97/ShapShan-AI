package kz.shapshan.research;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ResearchController {
    private final ResearchStore store;
    private final ContextLibrary contexts;
    private final io.micrometer.core.instrument.MeterRegistry metrics;

    public ResearchController(
            ResearchStore store,
            io.micrometer.core.instrument.MeterRegistry metrics,
            ContextLibrary contexts) {
        this.contexts = contexts;
        this.metrics = metrics;
        this.store = store;
    }

    public record Request(@NotNull UUID contentId, boolean enrich) {}

    @PostMapping("/research")
    public ResponseEntity<ResearchStore.Ticket> submit(
            @Valid @RequestBody Request r, HttpServletRequest request) {
        contexts.enrich(r.contentId());
        var ticket = store.submit(r.contentId(), r.enrich(), request.getRemoteAddr());
        metrics.counter(
                        "research.submissions",
                        "outcome",
                        ticket.reportId() != null
                                ? "report_reuse"
                                : ticket.reused() ? "active_reuse" : "queued")
                .increment();
        return ResponseEntity.status(ticket.reportId() != null ? 200 : 202).body(ticket);
    }

    @GetMapping("/research/jobs/{id}")
    public ResearchStore.Job job(@PathVariable UUID id) {
        return store.job(id);
    }

    @GetMapping("/reports/{id}")
    public ResearchStore.Report report(@PathVariable UUID id) {
        return store.report(id);
    }

    @GetMapping("/reports/{id}/understanding")
    public UnderstandingRenderer.Result understanding(@PathVariable UUID id) {
        return UnderstandingRenderer.render(store.report(id));
    }

    @GetMapping("/reports/{id}/sources")
    public java.util.List<ResearchStore.Fact> sources(@PathVariable UUID id) {
        return store.report(id).claims();
    }

    @GetMapping("/content/{id}/report")
    public ResearchStore.Report current(@PathVariable UUID id) {
        return store.current(id);
    }
}
