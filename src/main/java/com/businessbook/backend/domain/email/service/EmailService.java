package com.businessbook.backend.domain.email.service;

import reactor.core.publisher.Mono;

/**
 * Service interface for sending emails.
 */
public interface EmailService {

    /**
     * Send an email verification link to the user.
     *
     * @param toEmail  Recipient email address
     * @param userName User's display name
     * @param token    Verification token
     * @return Mono<Void>
     */
    Mono<Void> sendVerificationEmail(String toEmail, String userName, String token);

    /**
     * Send a password reset link to the user.
     *
     * @param toEmail  Recipient email address
     * @param userName User's display name
     * @param token    Reset token
     * @return Mono<Void>
     */
    Mono<Void> sendPasswordResetEmail(String toEmail, String userName, String token);

    /**
     * Send a welcome email after successful verification.
     *
     * @param toEmail  Recipient email address
     * @param userName User's display name
     * @return Mono<Void>
     */
    Mono<Void> sendWelcomeEmail(String toEmail, String userName);
}
