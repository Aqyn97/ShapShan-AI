package kz.shapshan.release;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.CacheControl;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.config.annotation.*;

import java.io.IOException;
import java.time.Duration;

@Component
@Profile("prod")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ProductionWeb extends OncePerRequestFilter implements WebMvcConfigurer {
    private final String origin;

    public ProductionWeb(@Value("${release.public-origin}") String origin) {
        this.origin = origin.replaceAll("/$", "");
    }

    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("classpath:/static/assets/")
                .setCacheControl(
                        CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
    }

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
            response.setHeader(
                    "Content-Security-Policy",
                    "default-src 'self'; script-src 'self'; style-src 'self'; connect-src 'self';"
                            + " img-src 'self' data:; object-src 'none'; base-uri 'none';"
                            + " frame-ancestors 'none'; form-action 'self'");
            if (!request.getRequestURI().startsWith("/assets/"))
                response.setHeader("Cache-Control", "no-store");
        }
        response.setHeader("Strict-Transport-Security", "max-age=31536000");
        String supplied = request.getHeader("Origin");
        if (!SetOfSafeMethods.contains(request.getMethod())
                && supplied != null
                && !origin.equals(supplied)) {
            response.setStatus(403);
            response.setContentType("application/problem+json");
            response.getWriter()
                    .write("{\"status\":403,\"detail\":\"Use the same-origin application.\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    private static final java.util.Set<String> SetOfSafeMethods =
            java.util.Set.of("GET", "HEAD", "OPTIONS");
}
