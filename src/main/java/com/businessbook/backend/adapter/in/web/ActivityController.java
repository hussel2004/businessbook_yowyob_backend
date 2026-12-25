package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.application.activity.ActivityService;
import com.businessbook.backend.application.activity.ActivityService.EngineEvent;
import com.businessbook.backend.application.activity.ActivityService.ManagedActivity;
import com.businessbook.backend.application.activity.ActivityService.PublicActivity;
import com.businessbook.backend.application.activity.ActivityService.PublicApplication;
import com.businessbook.backend.application.activity.ActivityService.Range;
import com.businessbook.backend.application.activity.ActivityService.Rule;
import com.businessbook.backend.application.activity.ActivityService.Slot;
import com.businessbook.backend.application.activity.ActivityService.Template;
import com.businessbook.backend.application.activity.OrderKind;
import com.businessbook.backend.infrastructure.exception.UnauthorizedException;
import com.businessbook.backend.infrastructure.security.AuthenticatedUser;
import com.businessbook.backend.infrastructure.security.SecurityContextUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Activité en ligne d'une entreprise. Les droits sont vérifiés par {@code OrganizationAccessFilter} : ouvrir et
 * fermer reviennent au propriétaire, régler revient à ceux qui peuvent modifier la fiche.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Activity", description = "Commandes, réservations et devis en ligne d'une entreprise, tenus par Business Core")
public class ActivityController {

    private final ActivityService activityService;
    private final SecurityContextUtils securityContext;

    public record ActivateRequest(@NotBlank(message = "Choisissez un type d'activité.") String template) {
    }

    public record StatusRequest(@NotNull Boolean paused) {
    }

    public record SettingsRequest(@NotNull Boolean openBooking) {
    }

    public record ScheduleRequest(@NotNull @Size(max = 50, message = "50 plages au plus.") List<@NotNull Range> ranges) {
    }

    public record RuleRequest(@NotBlank String type, @NotNull OrderKind kind, @NotNull BigDecimal threshold,
                              BigDecimal discount) {
    }

    // ==================== Visiteurs ====================

    @GetMapping("/organizations/{organizationId}/activity")
    @Operation(summary = "What a customer can ask online", description = "Kinds of request, services concerned and open days")
    public Mono<PublicActivity> getActivity(@PathVariable UUID organizationId) {
        return activityService.publicView(organizationId);
    }

    @GetMapping("/organizations/{organizationId}/slots")
    @Operation(summary = "Booking slots of a day", description = "Full slots are returned with 0 free place")
    public Mono<List<Slot>> getSlots(@PathVariable UUID organizationId,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                     @RequestParam(required = false) UUID serviceId) {
        return activityService.slots(organizationId, date, serviceId);
    }

    @GetMapping("/organizations/{organizationId}/applications")
    @Operation(summary = "Applications the business built with Business Core")
    public Mono<List<PublicApplication>> getApplications(@PathVariable UUID organizationId) {
        return activityService.applications(organizationId);
    }

    // ==================== Entreprise ====================

    @GetMapping("/activity/templates")
    @Operation(summary = "Kinds of activity a business can open")
    public Mono<List<Template>> getTemplates() {
        return user().flatMap(user -> activityService.templates(user.getTenantId()));
    }

    @GetMapping("/organizations/{organizationId}/activity/manage")
    @Operation(summary = "Activity settings", description = "State, opening hours, rules and services")
    public Mono<ManagedActivity> manage(@PathVariable UUID organizationId) {
        return activityService.manage(organizationId);
    }

    @GetMapping("/organizations/{organizationId}/activity/manage/traces")
    @Operation(summary = "Last operations executed by Business Core")
    public Mono<List<EngineEvent>> traces(@PathVariable UUID organizationId) {
        return activityService.events(organizationId);
    }

    @PostMapping("/organizations/{organizationId}/activity/activate")
    @Operation(summary = "Open the activity", description = "Owner only: the kernel checks the business is theirs")
    public Mono<ManagedActivity> activate(@PathVariable UUID organizationId, @Valid @RequestBody ActivateRequest request) {
        return user().flatMap(user -> activityService.activate(organizationId, request.template(), user));
    }

    @PutMapping("/organizations/{organizationId}/activity/status")
    @Operation(summary = "Pause or resume the activity")
    public Mono<ManagedActivity> setStatus(@PathVariable UUID organizationId, @Valid @RequestBody StatusRequest request) {
        return activityService.pause(organizationId, request.paused());
    }

    @PutMapping("/organizations/{organizationId}/activity/schedule")
    @Operation(summary = "Replace the booking hours")
    public Mono<ManagedActivity> setSchedule(@PathVariable UUID organizationId, @Valid @RequestBody ScheduleRequest request) {
        return activityService.schedule(organizationId, request.ranges());
    }

    @PutMapping("/organizations/{organizationId}/activity/settings")
    @Operation(summary = "Allow booking without choosing a service", description = "A restaurant table, for instance")
    public Mono<ManagedActivity> setSettings(@PathVariable UUID organizationId, @Valid @RequestBody SettingsRequest request) {
        return activityService.openBooking(organizationId, request.openBooking());
    }

    @PostMapping("/organizations/{organizationId}/activity/rules")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a rule", description = "Minimum, maximum, discount or alert")
    public Mono<Rule> addRule(@PathVariable UUID organizationId, @Valid @RequestBody RuleRequest request) {
        return activityService.addRule(organizationId, request.type(), request.kind(), request.threshold(), request.discount());
    }

    @DeleteMapping("/organizations/{organizationId}/activity/rules/{ruleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a rule")
    public Mono<Void> deleteRule(@PathVariable UUID organizationId, @PathVariable UUID ruleId) {
        return activityService.deleteRule(organizationId, ruleId);
    }

    @PostMapping("/organizations/{organizationId}/activity/sync")
    @Operation(summary = "Send the whole service catalogue again")
    public Mono<ManagedActivity> sync(@PathVariable UUID organizationId) {
        return activityService.sync(organizationId);
    }

    @DeleteMapping("/organizations/{organizationId}/activity")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Close the activity", description = "Refused while customers are waiting. History is kept.")
    public Mono<Void> close(@PathVariable UUID organizationId) {
        return activityService.close(organizationId);
    }

    private Mono<AuthenticatedUser> user() {
        return securityContext.getCurrentUser().switchIfEmpty(Mono.error(() -> new UnauthorizedException("Connexion requise")));
    }
}
