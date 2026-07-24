package com.businessbook.backend.infrastructure.email;

import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private TemplateEngine templateEngine;

    @Mock
    private MimeMessage mimeMessage;

    @InjectMocks
    private EmailServiceImpl emailService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(emailService, "fromAddress", "noreply@businessbook.com");
        ReflectionTestUtils.setField(emailService, "fromName", "BusinessBook");
        ReflectionTestUtils.setField(emailService, "frontendUrl", "http://localhost:3000");

        lenient().when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        lenient().when(templateEngine.process(anyString(), any(Context.class))).thenReturn("<html>Body</html>");
    }

    @Test
    @DisplayName("Should send verification email")
    void sendVerificationEmail_success() {
        StepVerifier.create(emailService.sendVerificationEmail("test@example.com", "Test User", "token123"))
                .verifyComplete();

        verify(mailSender).send(mimeMessage);
        verify(templateEngine).process(eq("email/verification-email"), any(Context.class));
    }

    @Test
    @DisplayName("Should send password reset email")
    void sendPasswordResetEmail_success() {
        StepVerifier.create(emailService.sendPasswordResetEmail("test@example.com", "Test User", "token123"))
                .verifyComplete();

        verify(mailSender).send(mimeMessage);
        verify(templateEngine).process(eq("email/password-reset-email"), any(Context.class));
    }

    @Test
    @DisplayName("Should send welcome email")
    void sendWelcomeEmail_success() {
        StepVerifier.create(emailService.sendWelcomeEmail("test@example.com", "Test User"))
                .verifyComplete();

        verify(mailSender).send(mimeMessage);
        verify(templateEngine).process(eq("email/welcome-email"), any(Context.class));
    }
}
