package com.businessbook.backend.domain.billing;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Catalogue tarifaire de BusinessBook — source de vérité des montants.
 *
 * <p>La documentation du kernel est explicite : le montant encaissé ne doit jamais provenir du
 * client. Le frontend affiche ces tarifs (via {@code GET /api/billing/catalog}) mais n'envoie
 * jamais de prix — il choisit une formule ou un emplacement, et le serveur recalcule.
 *
 * <p>Les tarifs sont alignés sur le catalogue du kernel ({@code GET /api/service-pricing}), qui
 * facture chaque service 1 000 XAF/mois et 10 000 XAF/an. Le kernel ne connaissant que MONTHLY et
 * YEARLY, le palier trimestriel est propre à BusinessBook et s'intercale entre les deux.
 */
public final class BillingCatalog {

    private BillingCatalog() {
    }

    public static final String CURRENCY = "XAF";

    /** Tarif mensuel de référence, repris du catalogue kernel. */
    public static final BigDecimal BOOST_MONTHLY_PRICE = BigDecimal.valueOf(1_000);

    /**
     * Formules d'abonnement Boost. Le prix total est stocké tel quel plutôt que dérivé d'un
     * pourcentage : les tarifs kernel sont des montants ronds, pas des remises rondes
     * (10 000 XAF/an correspond à -16,67 %).
     */
    public enum BoostPlan {
        MONTHLY(1, 1_000),
        QUARTERLY(3, 2_800),
        YEARLY(12, 10_000);

        private final int months;
        private final BigDecimal totalPrice;

        BoostPlan(int months, long totalPrice) {
            this.months = months;
            this.totalPrice = BigDecimal.valueOf(totalPrice);
        }

        public int months() {
            return months;
        }

        public BigDecimal totalPrice() {
            return totalPrice;
        }

        /** Économie par rapport au paiement mensuel, en pourcentage arrondi (pour l'affichage). */
        public int discountPercent() {
            BigDecimal withoutDiscount = BOOST_MONTHLY_PRICE.multiply(BigDecimal.valueOf(months));
            if (withoutDiscount.signum() <= 0) {
                return 0;
            }
            double ratio = totalPrice.doubleValue() / withoutDiscount.doubleValue();
            return (int) Math.round((1 - ratio) * 100);
        }

        public static Optional<BoostPlan> from(String value) {
            if (value == null) {
                return Optional.empty();
            }
            return Arrays.stream(values())
                    .filter(p -> p.name().equalsIgnoreCase(value.trim()))
                    .findFirst();
        }
    }

    /**
     * Emplacements publicitaires, du plus visible au moins visible. L'identifiant correspond au
     * champ {@code adType}/{@code slot} de l'annonce.
     *
     * <p>Tarifs journaliers calés sur l'échelle du kernel : une semaine de l'emplacement le plus
     * visible (3 500 XAF) reste sous le prix d'un abonnement Boost annuel.
     */
    public enum AdPlacement {
        POPUP(500, 5),
        HOME_HERO(300, 4),
        HOME_SIDEBAR(200, 3),
        SEARCH_SIDEBAR(150, 2),
        ORG_DETAIL_SIDEBAR(100, 1);

        private final BigDecimal dailyRate;
        private final int visibilityLevel;

        AdPlacement(long dailyRate, int visibilityLevel) {
            this.dailyRate = BigDecimal.valueOf(dailyRate);
            this.visibilityLevel = visibilityLevel;
        }

        public BigDecimal dailyRate() {
            return dailyRate;
        }

        public int visibilityLevel() {
            return visibilityLevel;
        }

        public static Optional<AdPlacement> from(String value) {
            if (value == null) {
                return Optional.empty();
            }
            return Arrays.stream(values())
                    .filter(p -> p.name().equalsIgnoreCase(value.trim()))
                    .findFirst();
        }
    }

    /** Durées proposées pour une campagne, avec remise longue durée. */
    public record AdDuration(int days, int discountPercent) {
    }

    public static final List<AdDuration> AD_DURATIONS = List.of(
            new AdDuration(7, 0),
            new AdDuration(14, 5),
            new AdDuration(30, 10),
            new AdDuration(60, 15),
            new AdDuration(90, 20));

    /** Devis d'une campagne publicitaire. */
    public record AdQuote(
            AdPlacement placement,
            int days,
            BigDecimal dailyRate,
            BigDecimal basePrice,
            int discountPercent,
            BigDecimal discountAmount,
            BigDecimal totalPrice) {
    }

    /**
     * Calcule le montant d'une campagne. Seules les durées du catalogue sont acceptées : une durée
     * arbitraire permettrait de contourner la grille de remises.
     *
     * @throws IllegalArgumentException si la durée n'est pas au catalogue
     */
    public static AdQuote quoteAd(AdPlacement placement, int days) {
        AdDuration duration = AD_DURATIONS.stream()
                .filter(d -> d.days() == days)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Durée non proposée : " + days + " jours"));

        BigDecimal basePrice = placement.dailyRate().multiply(BigDecimal.valueOf(days));
        BigDecimal discountAmount = basePrice
                .multiply(BigDecimal.valueOf(duration.discountPercent()))
                .divide(BigDecimal.valueOf(100));

        return new AdQuote(
                placement,
                days,
                placement.dailyRate(),
                basePrice,
                duration.discountPercent(),
                discountAmount,
                basePrice.subtract(discountAmount));
    }
}
