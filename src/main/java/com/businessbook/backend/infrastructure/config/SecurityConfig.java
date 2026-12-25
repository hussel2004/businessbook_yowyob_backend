package com.businessbook.backend.infrastructure.config;

import com.businessbook.backend.infrastructure.security.JwtAuthenticationFilter;
import com.businessbook.backend.infrastructure.security.OrganizationAccess;
import com.businessbook.backend.infrastructure.security.OrganizationAccessFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebFluxSecurity
@EnableReactiveMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final OrganizationAccess organizationAccess;
    private final DatabaseClient databaseClient;
    private final ObjectMapper objectMapper;

    @Value("${app.cors.allowed-origins:https://businessbookr.vercel.app,http://localhost:3000}")
    private String allowedOrigins;

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(ServerHttpSecurity.CorsSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Auth proxy endpoints — aucun token requis
                        .pathMatchers("/api/auth/**").permitAll()
                        .pathMatchers("/api/public/**").permitAll()
                        .pathMatchers("/api/health/**").permitAll()
                        .pathMatchers("/uploads/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/uploads/kernel/**").permitAll()
                        .pathMatchers("/actuator/health").permitAll()
                        .pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/webjars/**").permitAll()
                        // Lectures réservées à l'entreprise : à déclarer avant la lecture publique
                        // générale. La propriété elle-même est vérifiée par OrganizationAccessFilter.
                        .pathMatchers(HttpMethod.GET,
                                "/api/organizations/my",
                                "/api/organizations/*/inquiries/**",
                                "/api/organizations/*/suggestions/**",
                                "/api/organizations/*/verification",
                                "/api/organizations/*/members",
                                "/api/organizations/*/ads",
                                "/api/organizations/*/boost",
                                "/api/organizations/*/reviews/manage",
                                "/api/organizations/*/reviews/check",
                                "/api/organizations/*/orders/**",
                                "/api/organizations/*/activity/manage/**").authenticated()
                        // Lecture publique
                        .pathMatchers(HttpMethod.GET, "/api/organizations/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/categories/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/search/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/ads/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/promotions/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/agencies/**").permitAll()
                        .pathMatchers(HttpMethod.POST, "/api/organizations/*/suggestions").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/posts/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/services/*").permitAll()
                        // Mesure d'audience : un visiteur anonyme compte aussi
                        .pathMatchers(HttpMethod.POST, "/api/analytics/view", "/api/analytics/click/*").permitAll()
                        // YowYob Search crawler
                        .pathMatchers(HttpMethod.GET, "/api/businessbook/search/documents").permitAll()
                        // Endpoints authentifiés (token kernel requis)
                        .pathMatchers("/api/uploads/signature").authenticated()
                        .anyExchange().authenticated())
                .addFilterAt(jwtAuthenticationFilter, SecurityWebFiltersOrder.AUTHENTICATION)
                .addFilterAfter(new OrganizationAccessFilter(organizationAccess, databaseClient, objectMapper),
                        SecurityWebFiltersOrder.AUTHORIZATION)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((exchange, e) ->
                                Mono.fromRunnable(() ->
                                        exchange.getResponse().setStatusCode(
                                                org.springframework.http.HttpStatus.UNAUTHORIZED))))
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .collect(java.util.stream.Collectors.toList());
        if (!origins.contains("http://localhost:3000")) origins.add("http://localhost:3000");
        if (!origins.contains("http://localhost:8080")) origins.add("http://localhost:8080");
        configuration.setAllowedOriginPatterns(origins);
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("Authorization", "Content-Disposition", "X-Request-Id"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    CorsWebFilter corsWebFilter() {
        return new CorsWebFilter(corsConfigurationSource());
    }
}
