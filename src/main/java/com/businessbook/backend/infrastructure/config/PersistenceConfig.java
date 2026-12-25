package com.businessbook.backend.infrastructure.config;

import com.businessbook.backend.infrastructure.persistence.UpsertR2dbcRepository;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;

/** Applique {@link UpsertR2dbcRepository} à tous les dépôts R2DBC de l'application. */
@Configuration
@EnableR2dbcRepositories(
        basePackages = "com.businessbook.backend.adapter.out.persistence",
        repositoryBaseClass = UpsertR2dbcRepository.class)
public class PersistenceConfig {
}
