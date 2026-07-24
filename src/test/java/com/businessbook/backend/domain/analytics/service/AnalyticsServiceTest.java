package com.businessbook.backend.domain.analytics.service;

import com.businessbook.backend.domain.analytics.model.AnalyticsEvent;
import com.businessbook.backend.domain.analytics.port.in.AnalyticsUseCase;
import com.businessbook.backend.domain.analytics.port.out.AnalyticsRepository;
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
class AnalyticsServiceTest {

        @Mock
        private AnalyticsRepository analyticsRepository;

        @InjectMocks
        private AnalyticsService analyticsService;

        @Nested
        @DisplayName("trackView")
        class TrackView {
                @Test
                @DisplayName("Should track view event")
                void trackView_success() {
                        AnalyticsUseCase.TrackEventCommand command = new AnalyticsUseCase.TrackEventCommand(
                                        "organization", UUID.randomUUID(), null, null, null, null, null, null, null,
                                        null, null, null,
                                        null);

                        when(analyticsRepository.save(any(AnalyticsEvent.class)))
                                        .thenAnswer(i -> Mono.just(i.getArgument(0)));

                        StepVerifier.create(analyticsService.trackView(command))
                                        .expectNextMatches(
                                                        event -> event.getEventType().equals(AnalyticsEvent.EVENT_VIEW)
                                                                        &&
                                                                        event.getTargetType().equals("organization"))
                                        .verifyComplete();
                }
        }

        @Nested
        @DisplayName("trackClick")
        class TrackClick {
                @Test
                @DisplayName("Should track click event with specific type")
                void trackClick_success() {
                        AnalyticsUseCase.TrackEventCommand command = new AnalyticsUseCase.TrackEventCommand(
                                        "phone", UUID.randomUUID(), "click_phone", null, null, null, null, null, null,
                                        null, null, null,
                                        null);

                        when(analyticsRepository.save(any(AnalyticsEvent.class)))
                                        .thenAnswer(i -> Mono.just(i.getArgument(0)));

                        StepVerifier.create(analyticsService.trackClick(command))
                                        .expectNextMatches(event -> event.getEventType().equals("click_phone"))
                                        .verifyComplete();
                }
        }
}
