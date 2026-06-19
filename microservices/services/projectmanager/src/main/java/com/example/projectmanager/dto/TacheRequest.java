package com.example.projectmanager.dto;

import com.example.projectmanager.model.TachePriority;
import com.example.projectmanager.model.TacheStatut;

import java.time.LocalDate;

/**
 * DTO pour créer ou modifier une tâche depuis le frontend.
 */
public class TacheRequest {

    private Long id; // ✅ ajouté

    private String titre; // nom de la tâche

    private String description;

    private TacheStatut statut;

    private TachePriority priorite;

    private LocalDate dateDebut;

    private LocalDate dateFin;

    private String ajoutePar; // ✅ ajouté

    public TacheRequest() {}

    // ✅ GETTERS
    public Long getId() { return id; }

    public String getTitre() { return titre; }

    public String getDescription() { return description; }

    public TacheStatut getStatut() { return statut; }

    public TachePriority getPriorite() { return priorite; }

    public LocalDate getDateDebut() { return dateDebut; }

    public LocalDate getDateFin() { return dateFin; }

    public String getAjoutePar() { return ajoutePar; }

    // ✅ SETTERS
    public void setId(Long id) { this.id = id; }

    public void setTitre(String titre) { this.titre = titre; }

    public void setDescription(String description) { this.description = description; }

    public void setStatut(TacheStatut statut) { this.statut = statut; }

    public void setPriorite(TachePriority priorite) { this.priorite = priorite; }

    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }

    public void setAjoutePar(String ajoutePar) { this.ajoutePar = ajoutePar; }
}