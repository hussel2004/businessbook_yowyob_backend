package com.businessbook.backend.infrastructure.ratelimit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * WebFilter for applying rate limiting to incoming requests.
 */
@Component
@Order(-1)
@RequiredArgsConstructor
@Slf4j
public class RateLimitFilter implements WebFilter {

    private final RateLimitService rateLimitService;

    private static final String RATE_LIMIT_REMAINING_HEADER = "X-RateLimit-Remaining";
    private static final String RATE_LIMIT_LIMIT_HEADER = "X-RateLimit-Limit";
    private static final String RATE_LIMIT_RETRY_AFTER_HEADER = "Retry-After";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        // Skip rate limiting for health checks, actuator, and static file endpoints
        if (path.startsWith("/actuator") || path.equals("/health") || path.startsWith("/uploads/")) {
            return chain.filter(exchange);
        }

        String clientId = getClientIdentifier(exchange);

        // Connexion, inscription, mot de passe oublié
        if (path.startsWith("/api/auth/") && HttpMethod.POST.equals(exchange.getRequest().getMethod())
                && !path.equals("/api/auth/logout")) {
            return rateLimitService.checkLoginRateLimit(clientId)
                    .flatMap(result -> handleRateLimitResult(exchange, chain, result));
        }

        // Apply search rate limiting for search endpoints
        if (path.contains("/search")) {
            return rateLimitService.checkSearchRateLimit(clientId)
                    .flatMap(result -> handleRateLimitResult(exchange, chain, result));
        }

        // Default API rate limiting
        return rateLimitService.checkApiRateLimit(clientId)
                .flatMap(result -> handleRateLimitResult(exchange, chain, result));
    }

    private Mono<Void> handleRateLimitResult(
            ServerWebExchange exchange,
            WebFilterChain chain,
            RateLimitService.RateLimitResult result) {

        // Add rate limit headers
        exchange.getResponse().getHeaders().add(RATE_LIMIT_REMAINING_HEADER, String.valueOf(result.remaining()));
        exchange.getResponse().getHeaders().add(RATE_LIMIT_LIMIT_HEADER, String.valueOf(result.limit()));

        if (!result.allowed()) {
            exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
            exchange.getResponse().getHeaders().add(RATE_LIMIT_RETRY_AFTER_HEADER, "60");
            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
            return exchange.getResponse().writeWith(Mono.fromSupplier(() -> exchange.getResponse().bufferFactory()
                    .wrap("{\"status\":429,\"message\":\"Trop de requêtes. Réessayez dans une minute.\"}"
                            .getBytes(StandardCharsets.UTF_8))));
        }

        return chain.filter(exchange);
    }

    private String getClientIdentifier(ServerWebExchange exchange) {
        // Try to get client IP from X-Forwarded-For header (for proxied requests)
        String forwardedFor = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isEmpty()) {
            return forwardedFor.split(",")[0].trim();
        }

        // Fall back to remote address
        return Optional.ofNullable(exchange.getRequest().getRemoteAddress())
                .map(InetSocketAddress::getAddress)
                .map(addr -> addr.getHostAddress())
                .orElse("unknown");
    }
}
