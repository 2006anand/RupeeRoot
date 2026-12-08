package com.rupeeroot.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Adapts Railway environment variables (DATABASE_URL, PG*, RAILWAY_PUBLIC_DOMAIN,
 * RAILWAY_ENVIRONMENT) into Spring Boot properties so Railway deploys work out of the box.
 */
public class RailwayEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 5;
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Map<String, Object> overrides = new HashMap<>();

        String explicitProfile = environment.getProperty("SPRING_PROFILES_ACTIVE");
        String railwayEnv = environment.getProperty("RAILWAY_ENVIRONMENT");
        String railwayServiceId = environment.getProperty("RAILWAY_SERVICE_ID");
        if ((explicitProfile == null || explicitProfile.isBlank())
                && ((railwayEnv != null && !railwayEnv.isBlank())
                    || (railwayServiceId != null && !railwayServiceId.isBlank()))) {
            overrides.put("spring.profiles.active", "prod");
        }

        String rawDbUrl = environment.getProperty("DATABASE_URL");
        String explicitJdbc = environment.getProperty("SPRING_DATASOURCE_URL");
        if ((explicitJdbc == null || explicitJdbc.isBlank())
                && rawDbUrl != null
                && (rawDbUrl.startsWith("postgres://") || rawDbUrl.startsWith("postgresql://"))) {
            applyParsedDatabaseUrl(rawDbUrl, overrides);
        }

        String railwayDomain = environment.getProperty("RAILWAY_PUBLIC_DOMAIN");
        String explicitCors = environment.getProperty("APP_CORS_ALLOWED_ORIGINS");
        if ((explicitCors == null || explicitCors.isBlank()) && railwayDomain != null && !railwayDomain.isBlank()) {
            overrides.put("app.cors.allowed-origins", "https://" + railwayDomain.trim());
        }

        if (!overrides.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource("railwayOverrides", overrides));
        }
    }

    static void applyParsedDatabaseUrl(String rawDbUrl, Map<String, Object> target) {
        String normalized = rawDbUrl.startsWith("postgres://")
                ? "postgresql://" + rawDbUrl.substring("postgres://".length())
                : rawDbUrl;
        URI uri = URI.create(normalized);
        int port = uri.getPort() > 0 ? uri.getPort() : 5432;
        String path = uri.getPath() != null ? uri.getPath() : "";
        String query = uri.getQuery() != null && !uri.getQuery().isBlank() ? "?" + uri.getQuery() : "";
        String jdbcUrl = "jdbc:postgresql://" + uri.getHost() + ":" + port + path + query;
        target.put("spring.datasource.url", jdbcUrl);

        String userInfo = uri.getRawUserInfo();
        if (userInfo != null && !userInfo.isBlank()) {
            int colon = userInfo.indexOf(':');
            if (colon >= 0) {
                target.put("spring.datasource.username", decode(userInfo.substring(0, colon)));
                target.put("spring.datasource.password", decode(userInfo.substring(colon + 1)));
            } else {
                target.put("spring.datasource.username", decode(userInfo));
            }
        }
    }

    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }
}
