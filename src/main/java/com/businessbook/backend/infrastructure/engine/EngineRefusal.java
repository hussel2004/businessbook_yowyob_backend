package com.businessbook.backend.infrastructure.engine;

import com.businessbook.backend.infrastructure.exception.BusinessException;
import org.springframework.http.HttpStatus;

/**
 * Le moteur a répondu non : règle du commerçant, créneau complet, prix changé… Rien n'a été fait et recommencer à
 * l'identique donnerait la même réponse. Le message vient du moteur et peut être montré.
 */
public class EngineRefusal extends BusinessException {

    public static final String PRICE_CHANGED = "PRIX_MODIFIE";
    /** Une règle du commerçant n'est pas respectée ; le message dit laquelle. */
    public static final String RULE = "RULE_REFUSED";

    public EngineRefusal(HttpStatus status, String code, String message) {
        super(message, status, code);
    }

    /** Le moteur n'a pas la dernière version du catalogue : l'envoyer puis réessayer peut suffire. */
    public boolean staleCatalog() {
        return PRICE_CHANGED.equals(getErrorCode()) || getStatus() == HttpStatus.NOT_FOUND;
    }
}
