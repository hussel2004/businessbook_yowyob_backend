package com.businessbook.backend.adapter.out.persistence.billing;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Abonnement Boost d'une organisation. Le paiement vit dans le kernel : on ne conserve ici que la
 * référence de l'ordre d'encaissement et l'état métier qui en découle.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("boost_subscription")
public class BoostSubscriptionEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column("organization_id")
    private UUID organizationId;

    /** MONTHLY / QUARTERLY / YEARLY */
    @Column("billing_cycle")
    private String billingCycle;

    @Column("amount_paid")
    private BigDecimal amountPaid;

    private String currency;

    /** Ordre d'encaissement côté kernel (payment-core) */
    @Column("payment_order_id")
    private UUID paymentOrderId;

    /** PENDING / ACTIVE / EXPIRED / FAILED / CANCELLED */
    private String status;

    @Column("started_at")
    private Instant startedAt;

    @Column("expires_at")
    private Instant expiresAt;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;

    /** L'identifiant est choisi par l'application : sans ce drapeau, l'ajout serait pris pour une modification. */
    @Transient
    @Builder.Default
    private boolean isNew = false;

    @Override
    public boolean isNew() {
        return isNew;
    }

    /** Un abonnement n'est effectif que payé et non expiré. */
    public boolean isCurrentlyActive() {
        return "ACTIVE".equals(status)
                && expiresAt != null
                && expiresAt.isAfter(Instant.now());
    }
}
