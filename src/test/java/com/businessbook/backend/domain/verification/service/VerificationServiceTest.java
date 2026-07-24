package com.businessbook.backend.domain.verification.service;

import com.businessbook.backend.domain.verification.model.VerificationDocument;
import com.businessbook.backend.domain.verification.port.out.VerificationDocumentRepository;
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
class VerificationServiceTest {

    @Mock
    private VerificationDocumentRepository repository;

    @InjectMocks
    private VerificationService service;

    @Nested
    @DisplayName("submitDocument")
    class SubmitDocument {
        @Test
        @DisplayName("Should submit document with PENDING status")
        void submit_success() {
            when(repository.save(any(VerificationDocument.class))).thenAnswer(i -> Mono.just(i.getArgument(0)));

            VerificationDocument doc = VerificationDocument.builder()
                    .organizationId(UUID.randomUUID())
                    .fileUrl("http://example.com/doc.pdf")
                    .build();

            StepVerifier.create(service.submitDocument(doc))
                    .expectNextMatches(d -> d.getStatus().equals(VerificationDocument.STATUS_PENDING) &&
                            d.getId() != null)
                    .verifyComplete();
        }
    }
}
