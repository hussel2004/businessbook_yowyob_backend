package com.businessbook.backend.infrastructure.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "kernel")
public class KernelProperties {

    private String baseUrl;
    private String clientId;
    private String apiKey;
    private String jwksUri;
}
