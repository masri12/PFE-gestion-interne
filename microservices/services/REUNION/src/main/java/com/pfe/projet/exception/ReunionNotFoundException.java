package com.pfe.projet.exception;

// CORRECTIONS :
// - Suppression du champ 'msg' redondant (RuntimeException.getMessage() suffit)
// - Suppression de @EqualsAndHashCode (inutile sur une exception)
public class ReunionNotFoundException extends RuntimeException {

    public ReunionNotFoundException() {
        super("Réunion introuvable");
    }

    public ReunionNotFoundException(String message) {
        super(message);
    }
}
