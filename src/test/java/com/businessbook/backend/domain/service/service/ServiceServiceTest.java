package com.businessbook.backend.domain.service.service;

import com.businessbook.backend.domain.service.model.Service;
import com.businessbook.backend.domain.service.port.in.ServiceUseCase;
import com.businessbook.backend.domain.service.port.out.ServiceRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServiceServiceTest {

    @Mock
    private ServiceRepository serviceRepository;

    @InjectMocks
    private ServiceService serviceService;

    @Nested
    @DisplayName("createService")
    class CreateService {
        @Test
        @DisplayName("Should create service with correct order")
        void create_success() {
            when(serviceRepository.countByOrganizationId(any(UUID.class))).thenReturn(Mono.just(5L));
            when(serviceRepository.save(any(Service.class))).thenAnswer(i -> Mono.just(i.getArgument(0)));

            ServiceUseCase.CreateServiceCommand command = new ServiceUseCase.CreateServiceCommand(
                    null, UUID.randomUUID(), "Test Service", "Desc", "fixed", java.math.BigDecimal.valueOf(100.0), null,
                    "CAD", "hour", 60, null, true, null);

            StepVerifier.create(serviceService.createService(UUID.randomUUID(), command))
                    .expectNextMatches(s -> s.getDisplayOrder() == 5 &&
                            s.getName().equals("Test Service"))
                    .verifyComplete();
        }
    }
}
