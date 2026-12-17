package com.example.booking.config;

import org.springframework.stereotype.Component;

@Component
public final class Config {
    private static final String DEFAULT_BASE_URL = "http://localhost:8080";

    public String getBaseUrl() {
        String configured = System.getProperty("base.url");
        if (configured == null || configured.isBlank()) {
            configured = System.getenv("BASE_URL");
        }
        return configured == null || configured.isBlank() ? DEFAULT_BASE_URL : configured.trim();
    }
}
