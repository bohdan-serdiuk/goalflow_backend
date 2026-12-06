package com.goalflow.tracker.security;

import com.goalflow.tracker.config.AppProperties;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class AuthCookieFactory {

    public static final String REFRESH_COOKIE = "refresh_token";
    public static final String REFRESH_COOKIE_PATH = "/api/v1/auth";

    private final AppProperties.Cookie settings;
    private final JwtService jwtService;

    public AuthCookieFactory(AppProperties properties, JwtService jwtService) {
        this.settings = properties.cookie();
        this.jwtService = jwtService;
        validateSettings(settings);
    }

    public ResponseCookie accessCookie(String token) {
        return build(JwtAuthenticationFilter.ACCESS_COOKIE, token, "/", jwtService.accessExpiration());
    }

    public ResponseCookie refreshCookie(String token) {
        return build(REFRESH_COOKIE, token, REFRESH_COOKIE_PATH, jwtService.refreshExpiration());
    }

    public ResponseCookie clearAccessCookie() {
        return build(JwtAuthenticationFilter.ACCESS_COOKIE, "", "/", Duration.ZERO);
    }

    public ResponseCookie clearRefreshCookie() {
        return build(REFRESH_COOKIE, "", REFRESH_COOKIE_PATH, Duration.ZERO);
    }

    private static void validateSettings(AppProperties.Cookie settings) {
        String sameSite = settings.sameSite();
        if (!"Lax".equalsIgnoreCase(sameSite) && !"Strict".equalsIgnoreCase(sameSite)
                && !"None".equalsIgnoreCase(sameSite)) {
            throw new IllegalStateException("COOKIE_SAME_SITE must be Lax, Strict or None");
        }
        if ("None".equalsIgnoreCase(sameSite) && !settings.secure()) {
            throw new IllegalStateException("COOKIE_SAME_SITE=None requires COOKIE_SECURE=true");
        }
    }

    private ResponseCookie build(String name, String value, String path, Duration maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(settings.secure())
                .sameSite(settings.sameSite())
                .path(path)
                .maxAge(maxAge)
                .build();
    }
}
