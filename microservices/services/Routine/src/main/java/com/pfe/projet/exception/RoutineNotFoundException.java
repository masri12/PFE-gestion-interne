package com.pfe.projet.exception;

// CORRECTION : message corrigé "Reunion not found" → "Routine not found" (copier-coller bug)
public class RoutineNotFoundException extends RuntimeException {

    public RoutineNotFoundException() {
        super("Routine introuvable");
    }

    public RoutineNotFoundException(String message) {
        super(message);
    }
}
