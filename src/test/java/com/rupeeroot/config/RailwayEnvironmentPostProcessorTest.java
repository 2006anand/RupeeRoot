package com.rupeeroot.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.mock.env.MockEnvironment;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RailwayEnvironmentPostProcessorTest {

    @Test
    void parsesRailwayPostgresUrlAndPublicDomainAndActivatesProd() {
        MockEnvironment env = new MockEnvironment();
        env.getPropertySources().addFirst(new MapPropertySource("mockRailway", Map.of(
                "RAILWAY_ENVIRONMENT", "production",
                "DATABASE_URL", "postgresql://postgres:my%40pass@postgres.railway.internal:5432/railway",
                "RAILWAY_PUBLIC_DOMAIN", "rupeeroot-prod.up.railway.app"
        )));

        new RailwayEnvironmentPostProcessor().postProcessEnvironment(env, new SpringApplication());

        assertEquals("prod", env.getProperty("spring.profiles.active"));
        assertEquals("jdbc:postgresql://postgres.railway.internal:5432/railway", env.getProperty("spring.datasource.url"));
        assertEquals("postgres", env.getProperty("spring.datasource.username"));
        assertEquals("my@pass", env.getProperty("spring.datasource.password"));
        assertEquals("https://rupeeroot-prod.up.railway.app", env.getProperty("app.cors.allowed-origins"));
    }

    @Test
    void respectsExplicitJdbcUrlAndCors() {
        MockEnvironment env = new MockEnvironment();
        env.getPropertySources().addFirst(new MapPropertySource("explicit", Map.of(
                "SPRING_DATASOURCE_URL", "jdbc:postgresql://custom:5432/db",
                "DATABASE_URL", "postgres://u:p@ignored:5432/db",
                "APP_CORS_ALLOWED_ORIGINS", "https://custom.example.com",
                "RAILWAY_PUBLIC_DOMAIN", "ignored.up.railway.app"
        )));

        new RailwayEnvironmentPostProcessor().postProcessEnvironment(env, new SpringApplication());

        assertNull(env.getProperty("spring.datasource.url"));
        assertNull(env.getProperty("app.cors.allowed-origins"));
    }
}
