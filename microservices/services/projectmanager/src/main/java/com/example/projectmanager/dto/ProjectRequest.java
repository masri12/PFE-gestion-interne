package com.example.projectmanager.dto;

import com.example.projectmanager.model.ProjectStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ProjectRequest {

    @NotBlank(message = "Le nom du projet est obligatoire")
    private String nom;

    // Champ legacy — optionnel, remplacé par description côté frontend
    private String designation;

    // Champ envoyé par le frontend (mappé vers designation en base)
    private String description;

    @NotNull(message = "Le statut est obligatoire")
    private ProjectStatus status;

    private LocalDate dateDebut;

    private LocalDate dateFin;

    private String responsable;

    private Double budget;

    // Tâches optionnelles — peuvent être ajoutées séparément
    @Valid
    private List<TacheRequest> taches = new ArrayList<>();

    public ProjectRequest() {
    }

    // ── getters ───────────────────────────────────────────────────────────────────
    public String getNom()                    { return nom; }
    public String getDesignation()            { return designation; }
    public String getDescription()            { return description; }
    public ProjectStatus getStatus()          { return status; }
    public LocalDate getDateDebut()           { return dateDebut; }
    public LocalDate getDateFin()             { return dateFin; }
    public String getResponsable()            { return responsable; }
    public Double getBudget()                 { return budget; }
    public List<TacheRequest> getTaches()     { return taches; }

    // ── setters ───────────────────────────────────────────────────────────────────
    public void setNom(String nom)                         { this.nom = nom; }
    public void setDesignation(String designation)         { this.designation = designation; }
    public void setDescription(String description)         { this.description = description; }
    public void setStatus(ProjectStatus status)            { this.status = status; }
    public void setDateDebut(LocalDate dateDebut)          { this.dateDebut = dateDebut; }
    public void setDateFin(LocalDate dateFin)              { this.dateFin = dateFin; }
    public void setResponsable(String responsable)         { this.responsable = responsable; }
    public void setBudget(Double budget)                   { this.budget = budget; }
    public void setTaches(List<TacheRequest> taches)       { this.taches = taches; }

    // Résout la désignation en priorisant : designation > description > nom
    public String resolveDesignation() {
        if (designation != null && !designation.isBlank()) return designation;
        if (description  != null && !description.isBlank())  return description;
        return nom;
    }
}
