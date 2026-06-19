package com.pfe.projet.exception;

// CORRECTIONS : champ msg redondant supprimé, message default corrigé ("User not found" → "Notification introuvable")
public class NotificationNotFoundException extends RuntimeException {

    public NotificationNotFoundException() {
        super("Notification introuvable");
    }

    public NotificationNotFoundException(String message) {
        super(message);
    }
}
