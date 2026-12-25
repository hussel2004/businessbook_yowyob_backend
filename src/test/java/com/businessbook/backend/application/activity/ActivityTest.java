package com.businessbook.backend.application.activity;

import com.businessbook.backend.domain.service.model.Service;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.Adresse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.businessbook.backend.application.activity.OrderKind.BOOKING;
import static com.businessbook.backend.application.activity.OrderKind.ORDER;
import static com.businessbook.backend.application.activity.OrderKind.QUOTE;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Façon d'obtenir un service")
class ActivityTest {

    private static Activity activite(OrderKind... kinds) {
        return new Activity(UUID.randomUUID(), new Adresse(UUID.randomUUID(), UUID.randomUUID()), "AUTRE", "Autre",
                List.of(kinds), List.of(), false, false, false, Instant.now());
    }

    private static Service.ServiceBuilder prix(String type, Integer min, Integer max) {
        return Service.builder().priceType(type).currency("XAF").isActive(true)
                .priceMin(min == null ? null : BigDecimal.valueOf(min)).priceMax(max == null ? null : BigDecimal.valueOf(max));
    }

    @Test
    @DisplayName("sans choix du commerçant, la demande par défaut du modèle s'applique")
    void parDefaut() {
        assertThat(activite(ORDER, QUOTE).kindOf(prix("fixed", 5000, null).build())).contains(ORDER);
        assertThat(activite(BOOKING, ORDER).kindOf(prix("fixed", 5000, null).build())).contains(BOOKING);
        assertThat(activite(BOOKING, ORDER).kindOf(prix("negotiable", null, null).build())).contains(BOOKING);
        assertThat(activite().kindOf(prix("fixed", 5000, null).build())).isEmpty();
    }

    @Test
    @DisplayName("une durée et un prix ferme annoncent un rendez-vous, quand l'activité en prend")
    void duree() {
        assertThat(activite(ORDER, BOOKING).kindOf(prix("fixed", 1500, null).durationMinutes(15).build())).contains(BOOKING);
        assertThat(activite(QUOTE, BOOKING).kindOf(prix("free", null, null).durationMinutes(60).build())).contains(BOOKING);
        assertThat(activite(QUOTE, BOOKING).kindOf(prix("range", 1000, 5000).durationMinutes(60).build())).contains(QUOTE);
        assertThat(activite(ORDER, QUOTE).kindOf(prix("fixed", 1500, null).durationMinutes(15).build())).contains(ORDER);
        assertThat(activite(ORDER, BOOKING).kindOf(prix("fixed", 1500, null).durationMinutes(15).orderMode("ORDER").build())).contains(ORDER);
    }

    @Test
    @DisplayName("sans prix ferme, une commande devient un devis, ou rien")
    void sansPrix() {
        for (Service service : List.of(prix("range", 1000, 5000).build(), prix("from", 1000, null).build(),
                prix("fixed", null, null).build(), prix("fixed", 5000, null).currency("EUR").build())) {
            assertThat(service.unitPrice()).isEmpty();
            assertThat(activite(ORDER, QUOTE).kindOf(service)).contains(QUOTE);
            assertThat(activite(ORDER, BOOKING).kindOf(service)).isEmpty();
        }
        assertThat(prix("free", null, null).build().unitPrice()).contains(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("le choix du commerçant passe d'abord, dans la limite de ce que fait l'activité")
    void choix() {
        Activity salon = activite(BOOKING, ORDER);
        assertThat(salon.kindOf(prix("fixed", 5000, null).orderMode("ORDER").build())).contains(ORDER);
        assertThat(salon.kindOf(prix("fixed", 5000, null).orderMode("NONE").build())).isEmpty();
        assertThat(salon.kindOf(prix("fixed", 5000, null).orderMode("QUOTE").build())).contains(BOOKING);
        assertThat(salon.kindOf(prix("fixed", 5000, null).isActive(false).build())).isEmpty();
    }
}
