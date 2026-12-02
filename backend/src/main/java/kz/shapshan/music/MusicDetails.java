package kz.shapshan.music;

import kz.shapshan.catalog.ContentDetails;

import java.time.Instant;
import java.util.*;

public record MusicDetails(
        UUID id,
        String contentType,
        UUID recordingId,
        String title,
        Long durationMs,
        String disambiguation,
        List<MusicMetadata.ArtistCredit> artistCredits,
        List<MusicMetadata.Work> works,
        List<MusicMetadata.Release> releases,
        List<MusicMetadata.Credit> credits,
        List<String> coverage,
        Instant retrievedAt)
        implements ContentDetails {}
