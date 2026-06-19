package com.pfe.projet.exception;

public class InterventionNotFoundException extends RuntimeException {

    public InterventionNotFoundException() {
        super("Intervention introuvable");
    }

    public InterventionNotFoundException(String message) {
        super(message);
    }
}
