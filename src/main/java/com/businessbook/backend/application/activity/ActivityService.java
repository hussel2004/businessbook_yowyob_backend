package com.businessbook.backend.application.activity;

import com.businessbook.backend.application.activity.ActivityRepository.Business;
import com.businessbook.backend.domain.organization.port.in.CreateOrganizationUseCase;
import com.businessbook.backend.domain.service.port.out.ServiceRepository;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.Activite;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.Adresse;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.ApplicationPublique;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.EffetDeRegle;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.Plage;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.Regle;
import com.businessbook.backend.infrastructure.engine.EngineRefusal;
import com.businessbook.backend.infrastructure.exception.BusinessException;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.security.AuthenticatedUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Activité en ligne d'une entreprise : ce qu'elle accepte (commandes, réservations, devis), quand, et à quelles
 * conditions. Les règles et les horaires vivent dans Business Core ; l'annuaire garde le lien et le catalogue.
 */
@Component
public class ActivityService {

    /** Modèle dont l'usage est de réserver une table, pas une prestation. */
    private static final String RESTAURANT = "RESTAURANT";
    private static final Duration APPLICATIONS_EN_MEMOIRE = Duration.ofMinutes(5);
    private static final Duration ERREUR_EN_MEMOIRE = Duration.ofSeconds(30);

    private final ActivityRepository repository;
    private final ServiceRepository services;
    private final CatalogSync catalog;
    private final CreateOrganizationUseCase organizations;
    private final BusinessCoreClient engine;
    private final ZoneId zone;
    private final Map<UUID, Mono<List<PublicApplication>>> applications = new ConcurrentHashMap<>();

    public ActivityService(ActivityRepository repository, ServiceRepository services, CatalogSync catalog,
                           CreateOrganizationUseCase organizations, BusinessCoreClient engine,
                           @Value("${app.time-zone}") ZoneId zone) {
        this.repository = repository;
        this.services = services;
        this.catalog = catalog;
        this.organizations = organizations;
        this.engine = engine;
        this.zone = zone;
    }

    // ==================== Ce que voient les visiteurs ====================

    public enum Status {ACTIVE, PAUSED, NONE}

    /**
     * @param services façon d'obtenir chaque service actif ; un service absent est seulement présenté
     * @param openDays jours où l'on peut réserver, 1 = lundi
     * @param timeZone fuseau de l'entreprise, dans lequel s'affichent les rendez-vous
     */
    public record PublicActivity(Status status, String template, List<OrderKind> kinds, boolean openBooking,
                                 List<Integer> openDays, Map<UUID, OrderKind> services, String timeZone) {
    }

    /** Heures ISO avec le décalage de l'entreprise. */
    public record Slot(String start, String end, int freePlaces) {
    }

    public record PublicApplication(UUID id, String name, String description, String logoUrl, String color,
                                    String url, String supportEmail) {
    }

    public Mono<PublicActivity> publicView(UUID organizationId) {
        return openBusiness(organizationId)
                .flatMap(business -> repository.find(organizationId))
                .filter(activity -> engine.configured())
                .flatMap(activity -> services.findByOrganizationId(organizationId).collectList().map(liste -> {
                    Map<UUID, OrderKind> modes = new HashMap<>();
                    liste.forEach(s -> activity.kindOf(s).ifPresent(kind -> modes.put(s.getId(), kind)));
                    return new PublicActivity(activity.paused() ? Status.PAUSED : Status.ACTIVE, activity.template(),
                            activity.kinds(), activity.bookableWithoutService(), activity.openDays(), modes, zone.getId());
                }))
                .defaultIfEmpty(new PublicActivity(Status.NONE, null, List.of(), false, List.of(), Map.of(), zone.getId()));
    }

    /** Créneaux d'un jour, complets compris. Rien si l'entreprise ne prend pas de réservation. */
    public Mono<List<Slot>> slots(UUID organizationId, LocalDate date, UUID serviceId) {
        return openBusiness(organizationId)
                .flatMap(business -> repository.find(organizationId))
                .filter(activity -> !activity.paused() && activity.offers(OrderKind.BOOKING))
                .flatMap(activity -> duration(organizationId, serviceId)
                        .flatMap(duree -> engine.creneaux(activity.engine(), date, duree.orElse(null))))
                .map(creneaux -> creneaux.stream().map(c -> new Slot(c.debut(), c.fin(), c.placesLibres())).toList())
                .defaultIfEmpty(List.of());
    }

    private Mono<Optional<Integer>> duration(UUID organizationId, UUID serviceId) {
        return serviceId == null ? Mono.just(Optional.empty()) : services.findById(serviceId)
                .filter(s -> s.getOrganizationId().equals(organizationId))
                .switchIfEmpty(Mono.error(new NotFoundException("Service introuvable")))
                .map(s -> Optional.ofNullable(s.getDurationMinutes()));
    }

    /**
     * Applications que l'entreprise a construites avec Business Core et mises en production. Une page publique ne
     * doit pas dépendre du moteur : muet, il donne une liste vide.
     */
    public Mono<List<PublicApplication>> applications(UUID organizationId) {
        return openBusiness(organizationId)
                .filter(b -> engine.configured() && b.kernelOrgId() != null && b.kernelTenantId() != null)
                .flatMap(b -> applications.computeIfAbsent(b.kernelOrgId(), id -> engine.applications(b.kernelTenantId(), id)
                        .map(liste -> liste.stream().map(ActivityService::publique).toList())
                        .cache(liste -> APPLICATIONS_EN_MEMOIRE, erreur -> ERREUR_EN_MEMOIRE, () -> Duration.ZERO)))
                .onErrorResume(BusinessException.class, e -> Mono.empty())
                .defaultIfEmpty(List.of());
    }

    private static PublicApplication publique(ApplicationPublique a) {
        return new PublicApplication(a.id(), a.nom(), a.description(), a.logoUrl(), a.couleur(), a.siteWebUrl(),
                a.supportEmail());
    }

    private Mono<Business> openBusiness(UUID organizationId) {
        return repository.business(organizationId).filter(Business::open);
    }

    // ==================== Ce que règle l'entreprise ====================

    public record Template(String code, String name, String description, List<OrderKind> kinds) {
    }

    /** Horaires d'un jour. {@code day} : 1 = lundi. Une fin à 00:00 signifie minuit. */
    public record Range(int day, String start, String end, int stepMinutes, int places) {
    }

    /** @param type AVANCEE pour une règle écrite dans la console, qui ne se modifie pas ici */
    public record Rule(UUID id, String type, OrderKind kind, BigDecimal threshold, BigDecimal discount, String condition) {
    }

    /** @param orderMode choix du commerçant, null s'il suit le modèle ; @param kind ce que cela donne pour le client */
    public record ServiceMode(UUID id, String name, boolean active, String orderMode, OrderKind kind, boolean priced) {
    }

    /**
     * @param kernelLinked    l'entreprise est enregistrée auprès du kernel, condition pour ouvrir l'activité
     * @param engineAvailable faux si le moteur n'a pas répondu : {@code schedule} et {@code rules} sont alors null
     */
    public record ManagedActivity(Status status, boolean kernelLinked, boolean engineAvailable, String template,
                                  String templateName, Instant activatedAt, boolean catalogPending, boolean openBooking,
                                  List<OrderKind> kinds, List<Range> schedule, List<Rule> rules,
                                  List<ServiceMode> services, String timeZone) {
    }

    public record EngineEvent(UUID id, OrderKind kind, String operation, String status, BigDecimal amount,
                              String currency, String slot, List<String> notes, boolean sentToKernel, Instant createdAt) {
    }

    public Mono<List<Template>> templates(UUID tenantId) {
        return engine.modeles(tenantId).map(modeles -> modeles.stream()
                .map(m -> new Template(m.code(), m.nom(), m.description(), kinds(m.operations()))).toList());
    }

    public Mono<ManagedActivity> manage(UUID organizationId) {
        return business(organizationId).flatMap(business -> repository.find(organizationId)
                .flatMap(activity -> engine.activite(activity.engine())
                        .flatMap(etat -> refresh(activity, etat).flatMap(a -> view(a, etat)))
                        // Muet, ou l'application n'y est plus : la page reste utilisable, au moins pour fermer
                        .onErrorResume(BusinessException.class, e -> view(activity, null)))
                .defaultIfEmpty(new ManagedActivity(Status.NONE, business.kernelOrgId() != null, engine.configured(),
                        null, null, null, false, false, List.of(), null, null, List.of(), zone.getId())));
    }

    /** Le moteur fait foi : opérations, horaires et pause ont pu changer dans la console développeur. */
    private Mono<Activity> refresh(Activity activity, Activite etat) {
        List<OrderKind> kinds = kinds(etat.operations());
        List<Integer> days = days(etat.agenda());
        boolean paused = !"ACTIVE".equals(etat.cycleVie());
        if (kinds.equals(activity.kinds()) && days.equals(activity.openDays()) && paused == activity.paused()) {
            return Mono.just(activity);
        }
        return repository.refresh(activity.organizationId(), kinds, days, paused)
                .then(repository.find(activity.organizationId()));
    }

    private Mono<ManagedActivity> view(Activity a, Activite etat) {
        return services.findByOrganizationId(a.organizationId())
                .map(s -> new ServiceMode(s.getId(), s.getName(), !Boolean.FALSE.equals(s.getIsActive()),
                        s.getOrderMode(), a.kindOf(s).orElse(null), s.unitPrice().isPresent()))
                .collectList()
                .map(modes -> new ManagedActivity(a.paused() ? Status.PAUSED : Status.ACTIVE, true, etat != null,
                        a.template(), a.templateName(), a.activatedAt(), a.catalogPending(), a.openBooking(), a.kinds(),
                        etat == null ? null : etat.agenda().stream().map(ActivityService::range).toList(),
                        etat == null ? null : etat.regles().stream().map(ActivityService::rule).toList(),
                        modes, zone.getId()));
    }

    /** Ouvre l'activité avec la session du propriétaire. Répéter la demande rend l'activité déjà ouverte. */
    public Mono<ManagedActivity> activate(UUID organizationId, String template, AuthenticatedUser owner) {
        return linkedBusiness(organizationId)
                .flatMap(business -> engine.activer(owner.getRawToken(), business.kernelOrgId(), business.name(), template)
                        .flatMap(a -> repository.save(new Activity(organizationId, new Adresse(a.id(), a.tenantId()),
                                a.modele(), a.modeleNom(), kinds(a.operations()), days(a.agenda()),
                                RESTAURANT.equals(a.modele()), !"ACTIVE".equals(a.cycleVie()), true,
                                a.activeeLe() == null ? Instant.now() : a.activeeLe()))))
                .then(catalog.changed(organizationId))
                .then(Mono.defer(() -> manage(organizationId)));
    }

    /** Une entreprise créée pendant une coupure du kernel n'y est pas encore enregistrée : on retente ici. */
    private Mono<Business> linkedBusiness(UUID organizationId) {
        return business(organizationId)
                .filter(Business::open)
                .switchIfEmpty(Mono.error(new BusinessException("Cette entreprise est suspendue par l'administration.",
                        HttpStatus.CONFLICT, "BUSINESS_SUSPENDED")))
                .flatMap(b -> b.kernelOrgId() != null ? Mono.just(b)
                        : organizations.syncPendingOrganizations(b.ownerId()).then(business(organizationId)))
                .filter(b -> b.kernelOrgId() != null)
                .switchIfEmpty(Mono.error(new BusinessException("Votre entreprise n'est pas encore enregistrée auprès du "
                        + "kernel Yowyob, nécessaire pour ouvrir l'activité. Réessayez dans quelques minutes.",
                        HttpStatus.CONFLICT, "KERNEL_ORG_MISSING")));
    }

    public Mono<ManagedActivity> pause(UUID organizationId, boolean paused) {
        return activity(organizationId)
                .flatMap(a -> engine.mettreEnPause(a.engine(), paused).then(repository.pause(organizationId, paused)))
                .then(Mono.defer(() -> manage(organizationId)));
    }

    public Mono<ManagedActivity> schedule(UUID organizationId, List<Range> ranges) {
        List<Plage> plages = ranges.stream()
                .map(r -> new Plage(r.day(), r.start(), r.end(), r.stepMinutes(), r.places())).toList();
        return activity(organizationId)
                .flatMap(a -> engine.definirAgenda(a.engine(), plages))
                .then(Mono.defer(() -> manage(organizationId)));
    }

    public Mono<ManagedActivity> openBooking(UUID organizationId, boolean open) {
        return activity(organizationId)
                .flatMap(a -> repository.openBooking(organizationId, open))
                .then(Mono.defer(() -> manage(organizationId)));
    }

    public Mono<Rule> addRule(UUID organizationId, String type, OrderKind kind, BigDecimal threshold, BigDecimal discount) {
        Map<String, Object> regle = new HashMap<>();
        regle.put("type", type);
        regle.put("operation", kind.operation());
        regle.put("seuil", threshold);
        regle.put("remise", discount);
        return activity(organizationId).flatMap(a -> engine.ajouterRegle(a.engine(), regle)).map(ActivityService::rule);
    }

    public Mono<Void> deleteRule(UUID organizationId, UUID ruleId) {
        return activity(organizationId).flatMap(a -> engine.supprimerRegle(a.engine(), ruleId));
    }

    /** Renvoie tout le catalogue, avec l'erreur du moteur s'il refuse. */
    public Mono<ManagedActivity> sync(UUID organizationId) {
        return activity(organizationId).flatMap(catalog::send).then(Mono.defer(() -> manage(organizationId)));
    }

    public Mono<List<EngineEvent>> events(UUID organizationId) {
        return activity(organizationId).flatMap(a -> engine.traces(a.engine(), 50))
                .map(traces -> traces.stream().map(t -> new EngineEvent(t.id(),
                        OrderKind.ofOperation(t.operationNom()).orElse(null), t.operationNom(), t.statut(),
                        t.details() == null ? null : t.details().montant(),
                        t.details() == null ? null : t.details().devise(),
                        t.details() == null ? null : t.details().creneau(),
                        notes(t), t.transactionKernelId() != null, t.creeLe())).toList());
    }

    private static List<String> notes(BusinessCoreClient.Trace trace) {
        if (trace.messageErreur() != null) {
            return List.of(trace.messageErreur());
        }
        List<EffetDeRegle> regles = trace.details() == null ? null : trace.details().regles();
        return regles == null ? List.of() : regles.stream().map(EffetDeRegle::message).toList();
    }

    /**
     * Ferme l'activité. Refusé tant que des clients attendent : après la fermeture, leurs créneaux ne pourraient
     * plus être rendus. L'historique reste dans l'annuaire et dans le moteur.
     */
    public Mono<Void> close(UUID organizationId) {
        return repository.find(organizationId)
                .flatMap(activity -> repository.openOrders(organizationId)
                        .flatMap(n -> n == 0 ? Mono.empty() : Mono.error(new BusinessException(
                                "Il reste " + n + " demande" + (n > 1 ? "s" : "") + " en cours. Terminez-les ou annulez-les "
                                        + "avant de fermer l'activité.", HttpStatus.CONFLICT, "OPEN_ORDERS")))
                        .then(engine.fermer(activity.engine()))
                        // Déjà fermée côté moteur : il ne reste qu'à l'oublier ici
                        .onErrorResume(EngineRefusal.class, e -> e.getStatus() == HttpStatus.NOT_FOUND
                                ? Mono.empty() : Mono.error(e))
                        .then(repository.delete(organizationId)));
    }

    private Mono<Business> business(UUID organizationId) {
        return repository.business(organizationId)
                .switchIfEmpty(Mono.error(new NotFoundException("Entreprise introuvable")));
    }

    private Mono<Activity> activity(UUID organizationId) {
        return repository.find(organizationId).switchIfEmpty(Mono.error(new BusinessException(
                "L'activité de cette entreprise n'est pas ouverte.", HttpStatus.CONFLICT, "ACTIVITY_CLOSED")));
    }

    private static List<OrderKind> kinds(List<String> operations) {
        return operations == null ? List.of()
                : operations.stream().map(OrderKind::ofOperation).flatMap(Optional::stream).toList();
    }

    private static List<Integer> days(List<Plage> agenda) {
        return agenda == null ? List.of() : agenda.stream().map(Plage::jour).distinct().sorted().toList();
    }

    private static Range range(Plage p) {
        return new Range(p.jour(), p.debut().substring(0, 5), p.fin().substring(0, 5), p.pasMinutes(), p.places());
    }

    private static Rule rule(Regle r) {
        return new Rule(r.id(), r.type(), r.operation() == null ? null : OrderKind.ofOperation(r.operation()).orElse(null),
                r.seuil(), r.remise(), r.condition());
    }
}
