package com.pfe.projet.exception;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException() {
        super("Utilisateur introuvable");
    }

    public UserNotFoundException(String message) {
        super(message);
    }
}
