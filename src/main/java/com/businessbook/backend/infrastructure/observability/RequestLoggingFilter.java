package com.businessbook.backend.infrastructure.observability;

import lombok.extern.slf4j.Slf4j;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * WebFilter for structured request/response logging with correlation IDs.
 */
@Component
@Order(-3)
@Slf4j
public class RequestLoggingFilter implements WebFilter {

    private static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final String REQUEST_START_TIME = "requestStartTime";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        // Skip logging for health checks and static resources
        if (path.startsWith("/actuator") || path.equals("/health") || path.startsWith("/static")) {
            return chain.filter(exchange);
        }

        // Generate or extract request ID
        String requestId = exchange.getRequest().getHeaders().getFirst(REQUEST_ID_HEADER);
        if (requestId == null || requestId.isEmpty()) {
            requestId = UUID.randomUUID().toString().substring(0, 8);
        }

        // Add request ID to response headers
        exchange.getResponse().getHeaders().add(REQUEST_ID_HEADER, requestId);

        // Store start time for duration calculation
        long startTime = System.currentTimeMillis();
        exchange.getAttributes().put(REQUEST_START_TIME, startTime);

        HttpMethod method = exchange.getRequest().getMethod();
        String clientIp = getClientIp(exchange);

        String finalRequestId = requestId;

        // Log request
        log.info("REQ {} {} from {} [{}]", method, path, clientIp, requestId);

        return chain.filter(exchange)
                .doFinally(signalType -> {
                    long duration = System.currentTimeMillis() - startTime;
                    int statusCode = exchange.getResponse().getStatusCode() != null
                            ? exchange.getResponse().getStatusCode().value()
                            : 0;

                    // Log response with duration
                    log.info("RES {} {} {} {}ms [{}]",
                            method, path, statusCode, duration, finalRequestId);

                    // Log slow requests as warnings
                    if (duration > 1000) {
                        log.warn("SLOW {} {} took {}ms [{}]", method, path, duration, finalRequestId);
                    }
                });
    }

    private String getClientIp(ServerWebExchange exchange) {
        String forwardedFor = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isEmpty()) {
            return forwardedFor.split(",")[0].trim();
        }

        if (exchange.getRequest().getRemoteAddress() != null) {
            return exchange.getRequest().getRemoteAddress().getAddress().getHostAddress();
        }

        return "unknown";
    }
}
