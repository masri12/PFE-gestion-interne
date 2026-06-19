package com.pfe.projet.notifications;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

// CORRECTION : Lombok @Data remplace tous les getters/setters manuels
@Data
@NoArgsConstructor
public class ReunionNotificationDTO {

    private Long userId;
    private String userNom;
    private String titre;
    private String lieu;
    private String date;
    private String heure;
    private String description;
    private String type;
    private String descriptionAction;
    private Date dateAction;
}
