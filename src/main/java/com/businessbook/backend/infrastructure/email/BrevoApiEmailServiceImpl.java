package com.businessbook.backend.infrastructure.email;

import com.businessbook.backend.domain.email.service.EmailService;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Email service implementation using Brevo HTTP API (v3).
 * Useful when SMTP ports (587, 465, 2525) are blocked by the cloud provider.
 */
@Slf4j
@Service
@Primary
@ConditionalOnProperty(name = "app.email.provider", havingValue = "api")
@RequiredArgsConstructor
public class BrevoApiEmailServiceImpl implements EmailService {

    private final TemplateEngine templateEngine;
    private final WebClient.Builder webClientBuilder;

    @Value("${app.email.brevo-api-key}")
    private String brevoApiKey;

    @Value("${app.email.from-address}")
    private String fromAddress;

    @Value("${app.email.from-name}")
    private String fromName;

    @Value("${app.email.frontend-url}")
    private String frontendUrl;

    private static final String BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";

    @Override
    public Mono<Void> sendVerificationEmail(String toEmail, String userName, String token) {
        String verificationLink = frontendUrl + "/verify-email?token=" + token;

        Context context = new Context();
        context.setVariable("userName", userName != null ? userName : "Utilisateur");
        context.setVariable("verificationLink", verificationLink);
        context.setVariable("expirationHours", 24);

        String htmlContent = templateEngine.process("email/verification-email", context);

        return sendEmail(toEmail, userName, "Vérifiez votre adresse email - BusinessBook", htmlContent);
    }

    @Override
    public Mono<Void> sendPasswordResetEmail(String toEmail, String userName, String token) {
        String resetLink = frontendUrl + "/reset-password?token=" + token;

        Context context = new Context();
        context.setVariable("userName", userName != null ? userName : "Utilisateur");
        context.setVariable("resetLink", resetLink);
        context.setVariable("expirationMinutes", 30);

        String htmlContent = templateEngine.process("email/password-reset-email", context);

        return sendEmail(toEmail, userName, "Réinitialisation de mot de passe - BusinessBook", htmlContent);
    }

    @Override
    public Mono<Void> sendWelcomeEmail(String toEmail, String userName) {
        Context context = new Context();
        context.setVariable("userName", userName != null ? userName : "Utilisateur");
        context.setVariable("dashboardLink", frontendUrl + "/dashboard");
        context.setVariable("exploreLink", frontendUrl + "/search");

        String htmlContent = templateEngine.process("email/welcome-email", context);

        return sendEmail(toEmail, userName, "Bienvenue sur BusinessBook! \uD83C\uDF89", htmlContent);
    }

    private Mono<Void> sendEmail(String toEmail, String toName, String subject, String htmlContent) {
        BrevoEmailRequest request = BrevoEmailRequest.builder()
                .sender(new Sender(fromName, fromAddress))
                .to(List.of(new Recipient(toName != null ? toName : toEmail, toEmail)))
                .subject(subject)
                .htmlContent(htmlContent)
                .build();

        return webClientBuilder.build()
                .post()
                .uri(BREVO_API_URL)
                .header("api-key", brevoApiKey)
                .header("Content-Type", "application/json")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(String.class)
                .doOnSuccess(response -> log.info("Email sent successfully via Brevo API to: {}", toEmail))
                .doOnError(e -> log.error("Failed to send email via Brevo API to {}: {}", toEmail, e.getMessage()))
                .then();
    }

    @Data
    @Builder
    static class BrevoEmailRequest {
        private Sender sender;
        private List<Recipient> to;
        private String subject;
        private String htmlContent;
    }

    @Data
    @lombok.AllArgsConstructor
    static class Sender {
        private String name;
        private String email;
    }

    @Data
    @lombok.AllArgsConstructor
    static class Recipient {
        private String name;
        private String email;
    }
}
