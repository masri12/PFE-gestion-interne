package com.pfe.projet.keycloak;

public record KeycloakUserDto(
        String keycloakId,
        String nom,
        String prenom,
        String email,
        String role
) {}
