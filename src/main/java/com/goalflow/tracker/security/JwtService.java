package com.goalflow.tracker.security;

import com.goalflow.tracker.config.AppProperties;
import com.goalflow.tracker.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey accessKey;
    private final SecretKey refreshKey;
    private final Duration accessExpiration;
    private final Duration refreshExpiration;

    public JwtService(AppProperties properties) {
        AppProperties.Jwt jwt = properties.jwt();
        // hmacShaKeyFor rejects secrets shorter than 256 bits, so weak secrets fail at startup
        this.accessKey = Keys.hmacShaKeyFor(jwt.secret().getBytes(StandardCharsets.UTF_8));
        this.refreshKey = Keys.hmacShaKeyFor(jwt.refreshSecret().getBytes(StandardCharsets.UTF_8));
        this.accessExpiration = jwt.accessExpiration();
        this.refreshExpiration = jwt.refreshExpiration();
    }

    public String generateAccessToken(User user) {
        return buildToken(user, accessKey, accessExpiration);
    }

    public String generateRefreshToken(User user) {
        return buildToken(user, refreshKey, refreshExpiration);
    }

    public AuthUser parseAccessToken(String token) {
        Claims claims = parse(token, accessKey);
        return new AuthUser(
                Long.valueOf(claims.getSubject()),
                claims.get("email", String.class),
                claims.get("username", String.class));
    }

    public Long parseRefreshToken(String token) {
        return Long.valueOf(parse(token, refreshKey).getSubject());
    }

    public Duration accessExpiration() {
        return accessExpiration;
    }

    public Duration refreshExpiration() {
        return refreshExpiration;
    }

    private String buildToken(User user, SecretKey key, Duration lifetime) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("email", user.getEmail())
                .claim("username", user.getUsername())
                .issuedAt(new Date(now))
                .expiration(new Date(now + lifetime.toMillis()))
                .signWith(key)
                .compact();
    }

    private Claims parse(String token, SecretKey key) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
