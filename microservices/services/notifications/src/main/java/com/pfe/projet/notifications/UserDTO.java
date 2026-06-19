package com.pfe.projet.notifications;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// CORRECTION : @Data de Lombok suffit - suppression des getters/setters manuels et du Builder interne redondant
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserDTO {

    private Long id;
    private String nom;
    private String prenom;
    private String email;
}
