package com.businessbook.backend.infrastructure.security;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * WebFilter for adding security headers to all responses.
 */
@Component
@Order(-2)
public class SecurityHeadersFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        HttpHeaders headers = exchange.getResponse().getHeaders();

        // Prevent MIME type sniffing
        headers.add("X-Content-Type-Options", "nosniff");

        // Enable XSS protection
        headers.add("X-XSS-Protection", "1; mode=block");

        // Prevent clickjacking
        headers.add("X-Frame-Options", "DENY");

        // Strict Transport Security (HSTS) - enforce HTTPS
        headers.add("Strict-Transport-Security", "max-age=31536000; includeSubDomains; preload");

        // Content Security Policy
        headers.add("Content-Security-Policy", "default-src 'self'; frame-ancestors 'none'");

        // Referrer Policy
        headers.add("Referrer-Policy", "strict-origin-when-cross-origin");

        // Permissions Policy (formerly Feature-Policy)
        headers.add("Permissions-Policy", "geolocation=(), microphone=(), camera=()");

        // Cache control for API responses (no caching by default)
        if (headers.getFirst(HttpHeaders.CACHE_CONTROL) == null) {
            headers.add(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate, max-age=0");
        }

        return chain.filter(exchange);
    }
}
