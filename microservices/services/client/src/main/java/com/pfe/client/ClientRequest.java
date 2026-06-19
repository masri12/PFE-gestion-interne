package com.pfe.client;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record ClientRequest(
        Long id,

        @NotNull(message = "Le nom est obligatoire")
        String nom,

        @NotNull(message = "Le mail est obligatoire")
        @Email(message = "L'adresse email est invalide")
        String mail,

        @NotNull(message = "Le numéro de téléphone est obligatoire")
        @Pattern(regexp = "\\d{8}", message = "Le numéro de téléphone doit contenir exactement 8 chiffres")
        String numeroTelephone,

        @NotNull(message = "L'adresse est obligatoire")
        String adresse
) {
}
