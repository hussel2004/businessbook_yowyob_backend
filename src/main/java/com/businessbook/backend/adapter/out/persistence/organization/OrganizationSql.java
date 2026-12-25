package com.businessbook.backend.adapter.out.persistence.organization;

import java.text.Normalizer;
import java.util.Locale;

/** Morceaux de SQL communs à la recherche, à la carte et aux fiches ; « o » y désigne l'entreprise. */
public final class OrganizationSql {

    /** L'entreprise reçoit des commandes, réservations ou demandes de devis sur le site. */
    public static final String EN_LIGNE =
            "EXISTS (SELECT 1 FROM business_activation ba WHERE ba.organization_id = o.id AND NOT ba.is_paused)";

    /** Mise en avant payée (Boost) ou accordée par l'administration, tant qu'elle n'a pas expiré. */
    public static final String MISE_EN_AVANT = """
            (EXISTS (SELECT 1 FROM boost_subscription b WHERE b.organization_id = o.id
                     AND b.status = 'ACTIVE' AND b.expires_at > now())
             OR (o.is_featured = true AND (o.featured_until IS NULL OR o.featured_until > now())))""";

    /** L'entreprise est dans la catégorie « :categorie », son adresse courte ou son identifiant, ou dans une de ses sous-catégories. */
    public static final String DANS_CATEGORIE = """
            EXISTS (SELECT 1 FROM organization_category oc JOIN business_category bc ON bc.id = oc.category_id
                    LEFT JOIN business_category parente ON parente.id = bc.parent_id
                    WHERE oc.organization_id = o.id AND LOWER(:categorie) IN
                          (LOWER(bc.slug), CAST(bc.id AS text), LOWER(parente.slug), CAST(parente.id AS text)))""";

    private OrganizationSql() {
    }

    /** Équivalent SQL de {@link #normaliser}, sans exiger l'extension « unaccent » du serveur. */
    public static String sansAccent(String expression) {
        return "translate(lower(" + expression + "), 'àâäáãåéèêëíìîïóòôöõúùûüçñ', 'aaaaaaeeeeiiiiooooouuuucn')";
    }

    public static String normaliser(String texte) {
        return Normalizer.normalize(texte.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    /** « % » et « _ » saisis par l'utilisateur sont du texte, pas des jokers. */
    static String contient(String texte) {
        return "%" + normaliser(texte).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
