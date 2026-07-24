package com.businessbook.backend.infrastructure.config;

import com.businessbook.backend.domain.category.port.in.CategoryUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CategoryCountSyncInitializer implements ApplicationListener<ApplicationReadyEvent> {

    private final CategoryUseCase categoryUseCase;

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        log.info("Starting category count synchronization...");
        categoryUseCase.syncCategoryCounts().subscribe();
    }
}
