package com.example.booking.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public final class Config {

    @Value("${base.url}")
    private String baseUrl;

    public String getBaseUrl() {
        return baseUrl.trim();
    }
}
