package com.businessbook.backend.application.activity;

import java.util.Arrays;
import java.util.Optional;

/** Ce qu'un client peut demander à une entreprise, et l'opération du moteur qui le réalise. */
public enum OrderKind {
    ORDER("commande"),
    BOOKING("reservation"),
    QUOTE("devis");

    private final String operation;

    OrderKind(String operation) {
        this.operation = operation;
    }

    public String operation() {
        return operation;
    }

    /** Vide pour une opération ajoutée dans la console : le site ne sait pas la présenter. */
    public static Optional<OrderKind> ofOperation(String operation) {
        return Arrays.stream(values()).filter(k -> k.operation.equalsIgnoreCase(operation)).findFirst();
    }
}
