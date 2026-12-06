package com.goalflow.tracker.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String ACCESS_COOKIE = "access_token";
    static final String AUTH_ERROR_ATTRIBUTE = "goalflow.authError";

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        boolean rejected = false;
        for (String token : resolveTokens(request)) {
            try {
                AuthUser user = jwtService.parseAccessToken(token);
                var authentication = new UsernamePasswordAuthenticationToken(user, null, List.of());
                SecurityContextHolder.getContext().setAuthentication(authentication);
                rejected = false;
                break;
            } catch (JwtException | IllegalArgumentException ex) {
                rejected = true;
            }
        }
        if (rejected) {
            request.setAttribute(AUTH_ERROR_ATTRIBUTE, "Недійсний або прострочений токен");
        }
        filterChain.doFilter(request, response);
    }

    private List<String> resolveTokens(HttpServletRequest request) {
        List<String> tokens = new ArrayList<>(2);
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (ACCESS_COOKIE.equals(cookie.getName()) && !cookie.getValue().isBlank()) {
                    tokens.add(cookie.getValue());
                }
            }
        }
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            if (!token.isEmpty()) {
                tokens.add(token);
            }
        }
        return tokens;
    }
}
