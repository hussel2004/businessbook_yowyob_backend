package com.businessbook.backend.domain.promotion.service;

import com.businessbook.backend.domain.promotion.model.Promotion;
import com.businessbook.backend.domain.promotion.port.out.PromotionRepository;
import com.businessbook.backend.infrastructure.exception.BusinessException;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PromotionServiceTest {

    @Mock
    private PromotionRepository promotionRepository;

    @InjectMocks
    private PromotionService promotionService;

    private Promotion testPromotion;
    private final UUID promoId = UUID.randomUUID();
    private final UUID orgId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        testPromotion = Promotion.builder()
                .id(promoId)
                .organizationId(orgId)
                .title("Test Promo")
                .promoCode("SAVE20")
                .status(Promotion.STATUS_ACTIVE)
                .currentUses(0)
                .maxUses(100)
                .startDate(Instant.now().minusSeconds(3600))
                .endDate(Instant.now().plusSeconds(3600))
                .build();
    }

    @Nested
    @DisplayName("createPromotion")
    class CreatePromotion {
        @Test
        @DisplayName("Should create promotion with draft status")
        void create_success() {
            when(promotionRepository.save(any(Promotion.class)))
                    .thenAnswer(invocation -> {
                        Promotion p = invocation.getArgument(0);
                        return Mono.just(p);
                    });

            Promotion input = Promotion.builder().organizationId(orgId).title("New Promo").build();

            StepVerifier.create(promotionService.createPromotion(input))
                    .expectNextMatches(p -> p.getStatus().equals(Promotion.STATUS_DRAFT) &&
                            p.getCurrentUses() == 0 &&
                            p.getId() != null)
                    .verifyComplete();
        }
    }

    @Nested
    @DisplayName("countUse")
    class CountUse {
        @Test
        @DisplayName("Should count one use")
        void count_success() {
            when(promotionRepository.findById(promoId)).thenReturn(Mono.just(testPromotion));
            when(promotionRepository.incrementUseCount(promoId)).thenReturn(Mono.just(1));

            StepVerifier.create(promotionService.countUse(promoId))
                    .expectNext(testPromotion)
                    .verifyComplete();
        }

        @Test
        @DisplayName("Should fail once the last use is taken")
        void count_limitReached() {
            when(promotionRepository.findById(promoId)).thenReturn(Mono.just(testPromotion));
            when(promotionRepository.incrementUseCount(promoId)).thenReturn(Mono.just(0));

            StepVerifier.create(promotionService.countUse(promoId))
                    .expectError(BusinessException.class)
                    .verify();
        }

        @Test
        @DisplayName("Should fail when the promotion is not running")
        void count_notRunning() {
            testPromotion.setStatus(Promotion.STATUS_PAUSED);
            when(promotionRepository.findById(promoId)).thenReturn(Mono.just(testPromotion));

            StepVerifier.create(promotionService.countUse(promoId))
                    .expectError(BusinessException.class)
                    .verify();
        }
    }

    @Nested
    @DisplayName("activatePromotion")
    class ActivatePromotion {
        @Test
        @DisplayName("Should activate promotion")
        void activate_success() {
            testPromotion.setStatus(Promotion.STATUS_DRAFT);
            when(promotionRepository.findById(promoId)).thenReturn(Mono.just(testPromotion));
            when(promotionRepository.save(any(Promotion.class))).thenReturn(Mono.just(testPromotion));

            StepVerifier.create(promotionService.activatePromotion(promoId))
                    .expectNextMatches(p -> p.getStatus().equals(Promotion.STATUS_ACTIVE))
                    .verifyComplete();
        }
    }
}
