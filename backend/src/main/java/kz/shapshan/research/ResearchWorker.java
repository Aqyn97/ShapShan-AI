package kz.shapshan.research;

import io.micrometer.core.instrument.MeterRegistry;

import jakarta.annotation.PreDestroy;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.*;

@Component
public class ResearchWorker {
    private final CuratedContext curated;
    private final WikidataContext context;
    private final MusicContext musicContext;
    private final ResearchAiProvider ai;
    private final AiQuota quota;
    private final EvidenceEligibility eligibility;
    private final AiSelectionValidator validator;
    private final ResearchStore store;
    private final MeterRegistry metrics;
    private final boolean enabled;
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final Semaphore slots = new Semaphore(2);
    private final UUID worker = UUID.randomUUID();

    public ResearchWorker(
            CuratedContext curated,
            WikidataContext context,
            MusicContext musicContext,
            ResearchAiProvider ai,
            AiQuota quota,
            EvidenceEligibility eligibility,
            AiSelectionValidator validator,
            ResearchStore store,
            MeterRegistry metrics,
            @Value("${research.workers-enabled:true}") boolean enabled) {
        this.curated = curated;
        this.context = context;
        this.musicContext = musicContext;
        this.ai = ai;
        this.quota = quota;
        this.eligibility = eligibility;
        this.validator = validator;
        this.store = store;
        this.metrics = metrics;
        this.enabled = enabled;
    }

    @Scheduled(fixedDelay = 1000)
    public void tick() {
        if (!enabled) return;
        for (int i = 0; i < 2; i++) {
            if (!slots.tryAcquire()) return;
            executor.submit(
                    () -> {
                        try {
                            store.acquire(worker).ifPresent(this::run);
                        } finally {
                            slots.release();
                        }
                    });
        }
    }

    void run(ResearchStore.Lease lease) {
        long started = System.nanoTime();
        try {
            String contentType = store.contentType(lease.contentId());
            if (contentType.equals("MUSIC")) musicContext.enrich(lease.contentId());
            else {
                curated.enrich(lease.contentId());
                context.enrich(lease.contentId());
            }
            lease = store.refreshSnapshot(lease);
            var facts = store.facts(lease.snapshotId());
            var selected = facts.stream().map(ResearchStore.Fact::id).toList();
            String mode = "FACTS_ONLY";
            String limitation =
                    "No supported summary, themes or audience recommendations are available. Facts"
                            + " are source-supported, not independently verified.";
            if (contentType.equals("MUSIC"))
                limitation =
                        "Mood, listening suggestions and song interpretation are unavailable"
                            + " without supported contextual evidence. This report contains scoped"
                            + " metadata and credits, not audio analysis.";
            if (facts.stream().anyMatch(f -> f.field().startsWith("editorial.")))
                limitation =
                        "Contextual wording is project-authored and source-linked; editorial"
                            + " suggestions are subjective. Attribution does not establish"
                            + " independent factual verification or comprehensive literary or audio"
                            + " analysis.";
            var allowed = eligibility.forInference(facts, contentType);
            if (lease.mode().equals("ENRICH")
                    && ai.enabled()
                    && !allowed.isEmpty()
                    && quota.reserve(lease, 4000)) {
                if (!store.stage(lease, "GENERATING")) return;
                try {
                    var output =
                            contentType.equals("MUSIC")
                                    ? ai.select(allowed, contentType)
                                    : ai.select(allowed);
                    quota.outcome(
                            lease.id(), "SUCCEEDED", output.inputTokens(), output.outputTokens());
                    List<UUID> ordered;
                    try {
                        ordered = validator.validate(output.selection(), allowed);
                    } catch (RuntimeException rejected) {
                        metrics.counter("research.validation_rejected").increment();
                        throw rejected;
                    }
                    org.slf4j.LoggerFactory.getLogger(getClass())
                            .info(
                                    "event=research_ai_validated job_id={} selected_count={}"
                                            + " selection_fingerprint={} input_tokens={}"
                                            + " output_tokens={} total_tokens={}",
                                    lease.id(),
                                    ordered.size(),
                                    ResearchStore.hash(
                                            ordered.stream()
                                                    .map(UUID::toString)
                                                    .collect(
                                                            java.util.stream.Collectors.joining(
                                                                    ","))),
                                    output.inputTokens(),
                                    output.outputTokens(),
                                    output.totalTokens());
                    if (!ordered.isEmpty()) {
                        var combined = new java.util.ArrayList<UUID>(ordered);
                        for (var id : selected) if (!combined.contains(id)) combined.add(id);
                        selected = List.copyOf(combined);
                        mode = "AI_ORGANIZED";
                    }
                } catch (Exception unavailable) {
                    int status =
                            unavailable instanceof ResearchAiProvider.ProviderFailure failure
                                    ? failure.status()
                                    : -1;
                    quota.outcome(
                            lease.id(),
                            unavailable instanceof ResearchAiProvider.ProviderFailure failure
                                            && failure.rejected()
                                    ? "REJECTED"
                                    : "UNKNOWN",
                            null,
                            null);
                    org.slf4j.LoggerFactory.getLogger(getClass())
                            .warn(
                                    "event=research_ai_fallback job_id={} type={} status={}",
                                    lease.id(),
                                    unavailable.getClass().getSimpleName(),
                                    status);
                    metrics.counter("research.ai_fallback").increment();
                }
            }
            if (!store.stage(lease, "VALIDATING")) return;
            store.publish(
                    lease,
                    selected,
                    mode,
                    "DETERMINISTIC_FIXTURE".equals(ai.modelId())
                            ? "Synthetic deterministic AI fixture; no live inference. " + limitation
                            : limitation,
                    ai.modelId());
            metrics.counter("research.completed", "mode", mode).increment();
        } catch (Exception ex) {
            quota.outcome(lease.id(), "UNKNOWN", null, null);
            store.retry(lease);
            metrics.counter("research.failed").increment();
            org.slf4j.LoggerFactory.getLogger(getClass())
                    .warn(
                            "event=research_attempt_failed job_id={} type={}",
                            lease.id(),
                            ex.getClass().getSimpleName());
        } finally {
            metrics.timer("research.latency")
                    .record(System.nanoTime() - started, java.util.concurrent.TimeUnit.NANOSECONDS);
        }
    }

    @PreDestroy
    public void close() {
        executor.shutdownNow();
    }
}
