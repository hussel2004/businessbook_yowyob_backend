package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.NotificationResponse;
import com.businessbook.backend.domain.notification.model.Notification;
import com.businessbook.backend.domain.notification.port.in.NotificationUseCase;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.security.CurrentActor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller for Notification operations.
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Notification management operations")
public class NotificationController {

    private final NotificationUseCase notificationUseCase;
    private final CurrentActor currentActor;

    @GetMapping
    @Operation(summary = "List notifications for current user")
    public Flux<NotificationResponse> getNotifications(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return currentActor.find()
                .flatMapMany(actor -> notificationUseCase.getNotificationsByRecipient(actor.getId(), unreadOnly, page, size))
                .map(this::toResponse);
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Get unread notification count")
    public Mono<java.util.Map<String, Long>> getUnreadCount() {
        return currentActor.find()
                .flatMap(actor -> notificationUseCase.countUnread(actor.getId()))
                .defaultIfEmpty(0L)
                .map(count -> java.util.Collections.singletonMap("count", count));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a notification by ID")
    public Mono<NotificationResponse> getNotificationById(@PathVariable UUID id) {
        return laMienne(id)
                .map(this::toResponse);
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public Mono<NotificationResponse> markAsRead(@PathVariable UUID id) {
        return laMienne(id)
                .then(notificationUseCase.markAsRead(id))
                .map(this::toResponse);
    }

    @PostMapping("/read-all")
    @Operation(summary = "Mark all notifications as read")
    public Mono<Long> markAllAsRead() {
        return currentActor.requireId()
                .flatMap(notificationUseCase::markAllAsRead);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a notification")
    public Mono<Void> deleteNotification(@PathVariable UUID id) {
        return laMienne(id)
                .then(notificationUseCase.deleteNotification(id));
    }

    /** Même réponse que la notification n'existe pas ou soit à quelqu'un d'autre. */
    private Mono<Notification> laMienne(UUID id) {
        return currentActor.requireId()
                .flatMap(actorId -> notificationUseCase.getNotificationById(id)
                        .filter(notification -> actorId.equals(notification.getRecipientId())))
                .switchIfEmpty(Mono.error(new NotFoundException("Notification not found: " + id)));
    }

    private NotificationResponse toResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .type(notification.getType())
                .title(notification.getTitle())
                .body(notification.getBody())
                .actionUrl(notification.getActionUrl())
                .referenceType(notification.getReferenceType())
                .referenceId(notification.getReferenceId())
                .channel(notification.getChannel())
                .isRead(notification.getIsRead())
                .readAt(notification.getReadAt())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
