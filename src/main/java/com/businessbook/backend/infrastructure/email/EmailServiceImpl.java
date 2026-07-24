package com.businessbook.backend.infrastructure.email;

import com.businessbook.backend.domain.email.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/**
 * Email service implementation using Spring Mail and Thymeleaf templates.
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "app.email.provider", havingValue = "smtp", matchIfMissing = true)
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${app.email.from-address}")
    private String fromAddress;

    @Value("${app.email.from-name}")
    private String fromName;

    @Value("${app.email.frontend-url}")
    private String frontendUrl;

    @Override
    public Mono<Void> sendVerificationEmail(String toEmail, String userName, String token) {
        return Mono.fromRunnable(() -> {
            try {
                String verificationLink = frontendUrl + "/verify-email?token=" + token;

                Context context = new Context();
                context.setVariable("userName", userName != null ? userName : "Utilisateur");
                context.setVariable("verificationLink", verificationLink);
                context.setVariable("expirationHours", 24);

                String htmlContent = templateEngine.process("email/verification-email", context);

                sendHtmlEmail(toEmail, "Vérifiez votre adresse email - BusinessBook", htmlContent);

                log.info("Verification email sent successfully to: {}", toEmail);
            } catch (Exception e) {
                log.error("Failed to send verification email to {}: {}", toEmail, e.getMessage());
                throw new RuntimeException("Failed to send verification email", e);
            }
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    @Override
    public Mono<Void> sendPasswordResetEmail(String toEmail, String userName, String token) {
        return Mono.fromRunnable(() -> {
            try {
                String resetLink = frontendUrl + "/reset-password?token=" + token;

                Context context = new Context();
                context.setVariable("userName", userName != null ? userName : "Utilisateur");
                context.setVariable("resetLink", resetLink);
                context.setVariable("expirationMinutes", 30);

                String htmlContent = templateEngine.process("email/password-reset-email", context);

                sendHtmlEmail(toEmail, "Réinitialisation de mot de passe - BusinessBook", htmlContent);

                log.info("Password reset email sent successfully to: {}", toEmail);
            } catch (Exception e) {
                log.error("Failed to send password reset email to {}: {}", toEmail, e.getMessage());
                throw new RuntimeException("Failed to send password reset email", e);
            }
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    @Override
    public Mono<Void> sendWelcomeEmail(String toEmail, String userName) {
        return Mono.fromRunnable(() -> {
            try {
                Context context = new Context();
                context.setVariable("userName", userName != null ? userName : "Utilisateur");
                context.setVariable("dashboardLink", frontendUrl + "/dashboard");
                context.setVariable("exploreLink", frontendUrl + "/search");

                String htmlContent = templateEngine.process("email/welcome-email", context);

                sendHtmlEmail(toEmail, "Bienvenue sur BusinessBook! 🎉", htmlContent);

                log.info("Welcome email sent successfully to: {}", toEmail);
            } catch (Exception e) {
                log.error("Failed to send welcome email to {}: {}", toEmail, e.getMessage());
                // Don't throw - welcome email is not critical
            }
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    /**
     * Send an HTML email using JavaMailSender.
     */
    private void sendHtmlEmail(String to, String subject, String htmlContent)
            throws MessagingException, UnsupportedEncodingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(
                message,
                MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                StandardCharsets.UTF_8.name());

        helper.setFrom(fromAddress, fromName);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlContent, true);

        mailSender.send(message);
    }
}
