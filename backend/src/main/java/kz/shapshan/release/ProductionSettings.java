package kz.shapshan.release;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;

import java.net.*;
import java.util.*;

@Configuration
@Profile("prod")
public class ProductionSettings {
    @Bean
    static BeanFactoryPostProcessor productionConfigurationGuard(Environment env) {
        // Runs before datasource initialization, so an invalid TLS URL is never connected.
        validate(env);
        return factory -> {};
    }

    public static void validate(Environment env) {
        if (Arrays.stream(env.getActiveProfiles())
                .anyMatch(p -> Set.of("test", "fixture").contains(p))) throw invalid();
        String origin = env.getProperty("release.public-origin", "");
        URI uri;
        try {
            uri = URI.create(origin);
        } catch (Exception e) {
            throw invalid();
        }
        if (!"https".equals(uri.getScheme())
                || uri.getHost() == null
                || uri.getUserInfo() != null
                || uri.getQuery() != null
                || uri.getFragment() != null
                || !(uri.getPath().isEmpty() || uri.getPath().equals("/"))) throw invalid();
        if (!env.getProperty("release.private-database-confirmed", Boolean.class, false)
                || !"none".equals(env.getProperty("server.forward-headers-strategy", "none"))
                || env.getProperty("springdoc.api-docs.enabled", Boolean.class, false))
            throw invalid();
        String url = env.getProperty("spring.datasource.url", "");
        if (!url.startsWith("jdbc:postgresql://")) throw invalid();
        try {
            URI database = URI.create(url.substring(5));
            if (database.getHost() == null
                    || database.getUserInfo() != null
                    || database.getFragment() != null) throw invalid();
            var params = new HashMap<String, String>();
            for (String pair : Objects.requireNonNullElse(database.getRawQuery(), "").split("&")) {
                if (pair.isEmpty()) continue;
                String[] parts = pair.split("=", 2);
                if (parts.length != 2
                        || params.put(
                                        URLDecoder.decode(
                                                parts[0], java.nio.charset.StandardCharsets.UTF_8),
                                        URLDecoder.decode(
                                                parts[1], java.nio.charset.StandardCharsets.UTF_8))
                                != null) throw invalid();
            }
            if (!"verify-full".equals(params.get("sslmode"))
                    || params.containsKey("password")
                    || params.containsKey("user")
                    || params.containsKey("sslpassword")) throw invalid();
            String factory = params.get("sslfactory");
            if (factory != null && !factory.equals("org.postgresql.ssl.DefaultJavaSSLFactory"))
                throw invalid();
            if (factory == null
                    && (params.get("sslrootcert") == null
                            || !java.nio.file.Files.isRegularFile(
                                    java.nio.file.Path.of(params.get("sslrootcert")))))
                throw invalid();
        } catch (Exception e) {
            throw invalid();
        }
        String password = env.getProperty("spring.datasource.password", "");
        if (env.getProperty("spring.datasource.username", "").isBlank()
                || password.length() < 12
                || password.contains("replace-with")) throw invalid();
        if (env.getProperty("ai.enabled", Boolean.class, false)
                && (!env.getProperty("ai.free-only-confirmed", Boolean.class, false)
                        || env.getProperty("ai.api-key", "").isBlank())) throw invalid();
    }

    private static IllegalStateException invalid() {
        return new IllegalStateException(
                "Production configuration rejected. Review HTTPS origin, private database"
                    + " attestation, verified TLS, credentials, profiles and free-only AI settings."
                    + " Values are redacted.");
    }
}
