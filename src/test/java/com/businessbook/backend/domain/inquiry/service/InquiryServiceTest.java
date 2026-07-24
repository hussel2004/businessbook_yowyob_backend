package com.businessbook.backend.domain.inquiry.service;

import com.businessbook.backend.domain.inquiry.model.Inquiry;
import com.businessbook.backend.domain.inquiry.port.out.InquiryRepository;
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
class InquiryServiceTest {

    @Mock
    private InquiryRepository inquiryRepository;

    @InjectMocks
    private InquiryService inquiryService;

    @Nested
    @DisplayName("createInquiry")
    class CreateInquiry {
        @Test
        @DisplayName("Should create inquiry with NEW status")
        void create_success() {
            when(inquiryRepository.create(any(Inquiry.class)))
                    .thenAnswer(i -> Mono.just(i.getArgument(0)));

            Inquiry input = Inquiry.builder()
                    .organizationId(UUID.randomUUID())
                    .message("Does this work?")
                    .build();

            StepVerifier.create(inquiryService.createInquiry(input))
                    .expectNextMatches(i -> i.getStatus().equals(Inquiry.STATUS_NEW) &&
                            i.getCreatedAt() != null)
                    .verifyComplete();
        }
    }

    @Nested
    @DisplayName("replyToInquiry")
    class ReplyToInquiry {
        @Test
        @DisplayName("Should reply and update status")
        void reply_success() {
            UUID id = UUID.randomUUID();
            Inquiry existing = Inquiry.builder().id(id).status(Inquiry.STATUS_NEW).build();

            when(inquiryRepository.findById(id)).thenReturn(Mono.just(existing));
            when(inquiryRepository.update(any(Inquiry.class))).thenAnswer(i -> Mono.just(i.getArgument(0)));

            StepVerifier.create(inquiryService.replyToInquiry(id, "Yes it works"))
                    .expectNextMatches(i -> i.getStatus().equals(Inquiry.STATUS_REPLIED) &&
                            i.getReplyMessage().equals("Yes it works") &&
                            i.getRepliedAt() != null)
                    .verifyComplete();
        }
    }
}
