package com.example.projectmanager.dto;

import java.time.LocalDate;

/**
 * DTO simplifié pour l'ajout d'une tâche depuis le frontend Angular.
 * Le frontend envoie : { titre, description, dateEcheance }
 */
public class TacheSimpleRequest {

    private String titre;          // nom de la tâche
    private String description;    // description (ignorée, Tache n'a pas ce champ)
    private LocalDate dateEcheance; // date de fin — null = utilise dateFin du projet

    public TacheSimpleRequest() {
    }

    public String getTitre()               { return titre; }
    public String getDescription()         { return description; }
    public LocalDate getDateEcheance()     { return dateEcheance; }

    public void setTitre(String titre)                     { this.titre = titre; }
    public void setDescription(String description)         { this.description = description; }
    public void setDateEcheance(LocalDate dateEcheance)    { this.dateEcheance = dateEcheance; }
}