package com.businessbook.backend.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.web.reactive.config.ResourceHandlerRegistry;
import org.springframework.web.reactive.config.WebFluxConfigurer;
import org.springframework.web.reactive.resource.PathResourceResolver;

/**
 * Configuration to serve static files from the uploads directory.
 */
@Configuration
public class StaticResourceConfig implements WebFluxConfigurer {

    @Value("${app.upload.path:./uploads}")
    private String uploadPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String absolutePath = java.nio.file.Paths.get(uploadPath).toAbsolutePath().toUri().toString();
        if (!absolutePath.endsWith("/")) {
            absolutePath += "/";
        }
        // Serve uploads directory at /uploads/**
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(absolutePath)
                .resourceChain(true)
                .addResolver(new PathResourceResolver());
    }
}
