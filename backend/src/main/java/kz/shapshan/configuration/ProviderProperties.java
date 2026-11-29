package kz.shapshan.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.time.Duration;

@ConfigurationProperties("provider")
public record ProviderProperties(
        URI baseUrl, String userAgent, Duration interval, Duration timeout, int maxBytes) {}
