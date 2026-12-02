package kz.shapshan.music;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.time.Duration;

@ConfigurationProperties("musicbrainz")
public record MusicProperties(
        URI baseUrl, String userAgent, Duration interval, Duration timeout, int maxBytes) {
    @Override
    public String toString() {
        return "MusicProperties[redacted]";
    }
}
