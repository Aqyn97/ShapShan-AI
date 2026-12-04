package kz.shapshan.providers;

import kz.shapshan.shared.ApiFailure;

import java.util.*;

public interface ProviderGate {
    void await(String provider, long intervalMillis);

    void pause(String provider, long seconds);

    static void check(String provider) {
        if (!Set.of("OPEN_LIBRARY", "MUSICBRAINZ", "WIKIDATA").contains(provider))
            throw new IllegalArgumentException("Unapproved provider");
    }

    static ApiFailure paused(String provider, long seconds) {
        String name =
                provider.equals("MUSICBRAINZ")
                        ? "MusicBrainz"
                        : provider.equals("OPEN_LIBRARY") ? "Open Library" : "Wikidata";
        return new ApiFailure(
                503, name + " requested a pause. Please retry later.", seconds, "PROVIDER_PAUSED");
    }
}
