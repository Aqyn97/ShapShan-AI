package kz.shapshan.providers;

import kz.shapshan.shared.ApiFailure;

public final class ProviderDiagnostics {
    private ProviderDiagnostics() {}

    public static String classify(Throwable failure) {
        for (int i = 0; i < 12 && failure != null; i++, failure = failure.getCause()) {
            if (failure instanceof java.net.UnknownHostException) return "DNS";
            if (failure instanceof javax.net.ssl.SSLException) return "TLS";
            if (failure instanceof java.net.http.HttpConnectTimeoutException)
                return "CONNECT_TIMEOUT";
            if (failure instanceof java.net.SocketTimeoutException
                    || failure instanceof java.net.http.HttpTimeoutException
                    || failure instanceof java.util.concurrent.TimeoutException)
                return "RESPONSE_TIMEOUT";
            if (failure instanceof java.net.ConnectException) return "CONNECTION";
            if (failure instanceof tools.jackson.core.JacksonException) return "MALFORMED_PAYLOAD";
        }
        return "TRANSPORT";
    }

    public static void record(String provider, String code, int upstream) {
        ProviderGate.check(provider);
        if (!code.matches("[A-Z_0-9]{1,40}")) throw new IllegalArgumentException();
        org.slf4j.LoggerFactory.getLogger(ProviderDiagnostics.class)
                .warn(
                        "event=provider_failure provider={} category={} upstream_status={}",
                        provider,
                        code,
                        upstream);
        io.micrometer.core.instrument.Metrics.counter(
                        "provider.failures", "provider", provider, "category", code)
                .increment();
    }

    public static ApiFailure failure(String provider, String code, int upstream) {
        record(provider, code, upstream);
        String name = provider.equals("MUSICBRAINZ") ? "MusicBrainz" : "Open Library";
        return new ApiFailure(
                502, name + " could not return usable metadata. Please try again.", 5, code);
    }
}
