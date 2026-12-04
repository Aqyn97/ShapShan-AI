package kz.shapshan.configuration;

import com.github.benmanes.caffeine.cache.*;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class GuestSecurityFilter extends OncePerRequestFilter {
    // No forwarded-IP trust. Per-connection IP controls supplement a strict provider-wide bound.
    private final Cache<String, Window> clients =
            Caffeine.newBuilder()
                    .maximumSize(10_000)
                    .expireAfterAccess(Duration.ofMinutes(2))
                    .build();

    private static final class Window {
        long minute = System.currentTimeMillis() / 60000;
        int count;
    }

    private final int requestsPerMinute;

    public GuestSecurityFilter(
            @org.springframework.beans.factory.annotation.Value("${guest.requests-per-minute:60}")
                    int requestsPerMinute) {
        if (requestsPerMinute < 1 || requestsPerMinute > 1000)
            throw new IllegalArgumentException("Invalid guest rate limit");
        this.requestsPerMinute = requestsPerMinute;
    }

    private final AtomicInteger inFlight = new AtomicInteger();

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
        if (request.getRequestURI().startsWith("/api/")) {
            response.setHeader(
                    "Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'");
            response.setHeader("Cache-Control", "no-store");
        }
        if (!request.getRequestURI().startsWith("/api/")) {
            chain.doFilter(request, response);
            return;
        }
        var window = clients.get(request.getRemoteAddr(), ignored -> new Window());
        synchronized (window) {
            long minute = System.currentTimeMillis() / 60000;
            if (window.minute != minute) {
                window.minute = minute;
                window.count = 0;
            }
            if (++window.count > requestsPerMinute) {
                reject(response, 429, "Too many requests. Try again in a minute.", 60);
                return;
            }
        }
        if (!request.getMethod().equals("GET") && !request.getMethod().equals("HEAD")) {
            // A custom non-simple header plus JSON forces browser CORS preflight. No CORS is
            // enabled.
            // Reject cross-site fetch metadata, including sibling origins on the same site via
            // preflight.
            String site = request.getHeader("Sec-Fetch-Site");
            String type = request.getContentType();
            if (!"1".equals(request.getHeader("X-ShapShan-Guest"))
                    || type == null
                    || !type.split(";")[0].strip().equalsIgnoreCase("application/json")
                    || "cross-site".equals(site)) {
                reject(response, 403, "Use the same-origin application to select content.", 0);
                return;
            }
            if (request.getContentLengthLong() > 4096 || request.getContentLengthLong() < 0) {
                reject(response, 413, "A bounded JSON request body is required.", 0);
                return;
            }
        }
        if (inFlight.incrementAndGet() > 12) {
            inFlight.decrementAndGet();
            reject(response, 503, "The application is busy. Please retry shortly.", 2);
            return;
        }
        try {
            chain.doFilter(request, response);
        } finally {
            inFlight.decrementAndGet();
        }
    }

    private void reject(HttpServletResponse response, int code, String detail, int retry)
            throws IOException {
        response.setStatus(code);
        response.setContentType("application/problem+json");
        if (retry > 0) response.setHeader("Retry-After", Integer.toString(retry));
        response.getWriter()
                .write(
                        "{\"type\":\"about:blank\",\"title\":\"Request rejected\",\"status\":"
                                + code
                                + ",\"detail\":\""
                                + detail
                                + "\"}");
    }
}
