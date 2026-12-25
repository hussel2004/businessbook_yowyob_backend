package com.businessbook.backend.infrastructure.engine;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Accès au moteur Business Core.
 *
 * @param platformKey clé partagée entre les deux serveurs ; vide, les commandes en ligne sont désactivées
 */
@ConfigurationProperties(prefix = "engine")
public record EngineProperties(String baseUrl, String platformKey) {

    public EngineProperties {
        baseUrl = baseUrl == null ? "" : baseUrl.trim();
        platformKey = platformKey == null ? "" : platformKey.trim();
    }

    public boolean configured() {
        return !baseUrl.isEmpty() && !platformKey.isEmpty();
    }
}
