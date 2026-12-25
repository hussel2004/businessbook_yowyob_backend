package com.businessbook.backend.infrastructure.engine;

import com.businessbook.backend.infrastructure.exception.BusinessException;
import org.springframework.http.HttpStatus;

/**
 * Le moteur n'a pas répondu, ou pas de façon exploitable. On ne sait pas s'il a exécuté la demande : il faut la
 * répéter avec la même clé, jamais la considérer comme refusée.
 */
public class EngineUnavailable extends BusinessException {

    public EngineUnavailable(String cause) {
        super(cause, HttpStatus.SERVICE_UNAVAILABLE, "ENGINE_UNAVAILABLE");
    }
}
