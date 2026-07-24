package com.businessbook.backend.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI/Swagger configuration for API documentation.
 */
@Configuration
public class OpenApiConfig {

        @Value("${server.port:8080}")
        private int serverPort;

        @Value("${app.version:1.0.0}")
        private String appVersion;

        @Bean
        public OpenAPI customOpenAPI() {
                final String securitySchemeName = "bearerAuth";

                return new OpenAPI()
                                .info(new Info()
                                                .title("BusinessBook API")
                                                .version(appVersion)
                                                .description("""
                                                                BusinessBook API - A comprehensive business directory platform.

                                                                ## Features
                                                                - **Organizations**: Create and manage business profiles
                                                                - **Search**: Find businesses by location, category, and keywords
                                                                - **Reviews**: Submit and manage customer reviews
                                                                - **Analytics**: Track views, clicks, and engagement
                                                                - **Promotions**: Create and manage promotional campaigns
                                                                - **Notifications**: Real-time notifications for user activities

                                                                ## Authentication
                                                                All protected endpoints require a valid JWT token in the Authorization header:
                                                                ```
                                                                Authorization: Bearer <token>
                                                                ```

                                                                ## Rate Limiting
                                                                API requests are rate-limited. Check response headers for remaining quota:
                                                                - `X-RateLimit-Limit`: Maximum requests per window
                                                                - `X-RateLimit-Remaining`: Remaining requests in current window
                                                                """)
                                                .contact(new Contact()
                                                                .name("BusinessBook Team")
                                                                .email("support@businessbook.cm")
                                                                .url("https://businessbook.cm"))
                                                .license(new License()
                                                                .name("Proprietary")
                                                                .url("https://businessbook.cm/terms")))
                                .servers(List.of(
                                                new Server()
                                                                .url("http://localhost:" + serverPort)
                                                                .description("Local Development"),
                                                new Server()
                                                                .url("https://api.businessbook.cm")
                                                                .description("Production")))
                                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                                .components(new Components()
                                                .addSecuritySchemes(securitySchemeName,
                                                                new SecurityScheme()
                                                                                .name(securitySchemeName)
                                                                                .type(SecurityScheme.Type.HTTP)
                                                                                .scheme("bearer")
                                                                                .bearerFormat("JWT")
                                                                                .description("Enter JWT token")));
        }
}
