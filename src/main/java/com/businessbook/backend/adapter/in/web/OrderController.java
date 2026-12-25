package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.OrderResponse;
import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import com.businessbook.backend.adapter.in.web.dto.PlaceOrderRequest;
import com.businessbook.backend.application.activity.OrderKind;
import com.businessbook.backend.application.order.Order;
import com.businessbook.backend.application.order.Order.Party;
import com.businessbook.backend.application.order.OrderRepository.Summary;
import com.businessbook.backend.application.order.OrderService;
import com.businessbook.backend.application.order.OrderStatus;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.security.CurrentActor;
import com.businessbook.backend.infrastructure.security.OrganizationAccess;
import com.businessbook.backend.infrastructure.security.OrganizationAccess.Droit;
import com.businessbook.backend.infrastructure.security.SecurityContextUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

/**
 * Commandes, réservations et devis. Côté entreprise, l'appartenance à l'équipe est vérifiée par
 * {@code OrganizationAccessFilter} ; côté client, une demande n'est lue ou annulée que par son auteur.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Orders", description = "Commandes, réservations et devis")
public class OrderController {

    private final OrderService orders;
    private final CurrentActor currentActor;
    private final OrganizationAccess organizationAccess;
    private final ZoneId zone;

    public OrderController(OrderService orders, CurrentActor currentActor, OrganizationAccess organizationAccess,
                           @Value("${app.time-zone}") ZoneId zone) {
        this.orders = orders;
        this.currentActor = currentActor;
        this.organizationAccess = organizationAccess;
        this.zone = zone;
    }

    private static final String MESSAGE_TROP_LONG = "1000 caractères au plus.";

    public record AnswerRequest(@NotNull OrderStatus status, @Size(max = 1000, message = MESSAGE_TROP_LONG) String message) {
    }

    public record QuoteRequest(
            @NotNull(message = "Indiquez un montant.") @Positive(message = "Le montant doit être positif.")
            @DecimalMax(value = "999999999", message = "Ce montant est trop élevé.") BigDecimal amount,
            @Size(max = 1000, message = MESSAGE_TROP_LONG) String message) {
    }

    public record AcceptQuoteRequest(@NotNull BigDecimal amount) {
    }

    // ==================== Client ====================

    @PostMapping("/organizations/{organizationId}/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Order, book or ask for a quote",
            description = "The same id sent twice returns the same request. PROCESSING means Business Core has not answered yet.")
    public Mono<OrderResponse> place(@PathVariable UUID organizationId, @Valid @RequestBody PlaceOrderRequest r) {
        return currentActor.requireId()
                .flatMap(actorId -> orders.place(organizationId, actorId, new OrderService.Demand(r.id(), r.kind(),
                        r.serviceId(), r.quantity() == null ? 1 : r.quantity(), r.slot() == null ? null : r.slot().toInstant(),
                        r.agencyId(), r.customerName().trim(), r.customerPhone().trim(), texte(r.note()), r.expectedPrice())))
                .map(o -> OrderResponse.of(o, Party.CUSTOMER, zone));
    }

    @GetMapping("/orders/mine")
    @Operation(summary = "My requests, newest first")
    public Mono<PageResponse<OrderResponse>> mine(@RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return currentActor.requireId().flatMap(actorId -> orders.ofCustomer(actorId, page, size))
                .map(p -> presenter(p, Party.CUSTOMER));
    }

    @GetMapping("/orders/{id}")
    @Operation(summary = "One request", description = "Readable by its author and by the team of the business")
    public Mono<OrderResponse> get(@PathVariable UUID id) {
        return Mono.zip(orders.find(id), currentActor.requireId(), SecurityContextUtils.getActorId())
                .flatMap(t -> t.getT1().customerId().equals(t.getT2())
                        ? Mono.just(OrderResponse.of(t.getT1(), Party.CUSTOMER, zone))
                        : organizationAccess.autorise(t.getT3(), t.getT1().organizationId(), Droit.TRAITER)
                                .filter(equipe -> equipe)
                                .map(equipe -> OrderResponse.of(t.getT1(), Party.BUSINESS, zone)))
                .switchIfEmpty(Mono.error(() -> new NotFoundException("Demande introuvable")));
    }

    @PostMapping("/orders/{id}/cancel")
    @Operation(summary = "Cancel my request")
    public Mono<OrderResponse> cancel(@PathVariable UUID id) {
        return currentActor.requireId().flatMap(actorId -> orders.cancelMine(id, actorId))
                .map(o -> OrderResponse.of(o, Party.CUSTOMER, zone));
    }

    @PostMapping("/orders/{id}/accept-quote")
    @Operation(summary = "Accept the quote I received")
    public Mono<OrderResponse> acceptQuote(@PathVariable UUID id, @Valid @RequestBody AcceptQuoteRequest request) {
        return currentActor.requireId().flatMap(actorId -> orders.acceptQuote(id, actorId, request.amount()))
                .map(o -> OrderResponse.of(o, Party.CUSTOMER, zone));
    }

    // ==================== Entreprise ====================

    @GetMapping("/organizations/{organizationId}/orders")
    @Operation(summary = "Requests received", description = "sort=slot orders bookings by time instead of newest first")
    public Mono<PageResponse<OrderResponse>> received(@PathVariable UUID organizationId,
                                                      @RequestParam(required = false) List<OrderStatus> status,
                                                      @RequestParam(required = false) OrderKind kind,
                                                      @RequestParam(defaultValue = "recent") String sort,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return orders.ofBusiness(organizationId, status, kind, "slot".equals(sort), page, size)
                .map(p -> presenter(p, Party.BUSINESS));
    }

    @GetMapping("/organizations/{organizationId}/orders/summary")
    @Operation(summary = "What needs attention, and this month's figures")
    public Mono<Summary> summary(@PathVariable UUID organizationId) {
        return orders.summary(organizationId);
    }

    @PutMapping("/orders/{id}/status")
    @Operation(summary = "Accept, reject, complete or cancel", description = "A message is required to reject or cancel")
    public Mono<OrderResponse> answer(@PathVariable UUID id, @Valid @RequestBody AnswerRequest request) {
        return Mono.defer(() -> orders.answer(id, request.status(), texte(request.message())))
                .map(o -> OrderResponse.of(o, Party.BUSINESS, zone));
    }

    @PutMapping("/orders/{id}/quote")
    @Operation(summary = "Send or change a quote")
    public Mono<OrderResponse> quote(@PathVariable UUID id, @Valid @RequestBody QuoteRequest request) {
        return orders.quote(id, request.amount(), texte(request.message()))
                .map(o -> OrderResponse.of(o, Party.BUSINESS, zone));
    }

    private PageResponse<OrderResponse> presenter(PageResponse<Order> p, Party viewer) {
        return new PageResponse<>(p.getContent().stream().map(o -> OrderResponse.of(o, viewer, zone)).toList(),
                p.getPage(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }

    private static String texte(String saisie) {
        return saisie == null || saisie.isBlank() ? null : saisie.trim();
    }
}
