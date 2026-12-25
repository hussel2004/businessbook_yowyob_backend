package com.businessbook.backend.infrastructure.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Valide les JWT émis par le kernel YowYob et alimente le contexte Spring Security.
 *
 * Claims kernel attendus :
 *   sub         → userId (UUID)
 *   tid         → tenantId (UUID)
 *   oid         → organizationId (UUID, optionnel)
 *   permissions → List<String> ex. ["BUSINESS_OWNER", "ROLE_BUSINESS_OWNER", ...]
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter implements WebFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final ReactiveJwtDecoder kernelJwtDecoder;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String token = extractToken(exchange.getRequest());
        if (!StringUtils.hasText(token)) {
            return chain.filter(exchange);
        }

        // Seul le décodage peut être ignoré en cas d'erreur. La suite de la chaîne est appelée une fois
        // et une seule : l'inclure dans onErrorResume rejouait la requête entière à la moindre erreur.
        return kernelJwtDecoder.decode(token)
                .map(jwt -> authentifier(jwt, token))
                .onErrorResume(ex -> {
                    log.debug("JWT kernel invalide ou expiré : {}", ex.getMessage());
                    return Mono.just(Optional.empty());
                })
                .defaultIfEmpty(Optional.empty())
                .flatMap(auth -> auth
                        .map(a -> chain.filter(exchange)
                                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(a)))
                        .orElseGet(() -> chain.filter(exchange)));
    }

    private Optional<Authentication> authentifier(Jwt jwt, String token) {
        UUID userId = parseUuid(jwt.getSubject());
        if (userId == null) {
            log.debug("JWT sub '{}' n'est pas un UUID valide — authentification ignorée", jwt.getSubject());
            return Optional.empty();
        }

        UUID tenantId = parseUuid(jwt.getClaimAsString("tid"));
        UUID orgId = parseUuid(jwt.getClaimAsString("oid"));

        List<String> rawPermissions = jwt.getClaimAsStringList("permissions");
        List<String> permissions = rawPermissions != null ? rawPermissions : List.of();

        // Chaque permission devient une GrantedAuthority directement.
        // Le kernel émet déjà les formes "ROLE_X" et "X" en parallèle.
        List<SimpleGrantedAuthority> authorities = permissions.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());

        AuthenticatedUser principal = new AuthenticatedUser(userId, tenantId, orgId, permissions, token);
        return Optional.of(new UsernamePasswordAuthenticationToken(principal, null, authorities));
    }

    private String extractToken(ServerHttpRequest request) {
        String bearer = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(bearer) && bearer.startsWith(BEARER_PREFIX)) {
            return bearer.substring(BEARER_PREFIX.length());
        }
        return null;
    }

    private UUID parseUuid(String value) {
        if (!StringUtils.hasText(value)) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
