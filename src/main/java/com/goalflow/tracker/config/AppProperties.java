package com.goalflow.tracker.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app")
public record AppProperties(String timezone, Jwt jwt, Cookie cookie, Cors cors) {

    public record Jwt(String secret, String refreshSecret, Duration accessExpiration, Duration refreshExpiration) {
    }

    public record Cookie(boolean secure, String sameSite) {
    }

    public record Cors(String allowedOrigin) {
    }
}
