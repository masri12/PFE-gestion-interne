package com.example.projectmanager.dto;

import com.example.projectmanager.model.Project;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class ProjectResponse {

    private Long id;
    private String nom;
    private String designation;
    private String description;   // alias de designation — lu par le frontend
    private String status;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private String responsable;
    private Double budget;
    private List<TacheResponse> taches;

    public ProjectResponse() {
    }

    public static ProjectResponse fromEntity(Project project) {
        ProjectResponse r = new ProjectResponse();
        r.id          = project.getId();
        r.nom         = project.getNom();
        r.designation = project.getDesignation();
        r.description = project.getDesignation(); // même valeur, nom différent pour le frontend
        r.status      = project.getStatus() != null ? project.getStatus().name() : null;
        r.dateDebut   = project.getDateDebut();
        r.dateFin     = project.getDateFin();
        r.responsable = project.getResponsable();
        r.budget      = project.getBudget();
        r.taches      = project.getTaches()
                .stream()
                .sorted(Comparator.comparing(t -> t.getDateDebut(), Comparator.nullsLast(Comparator.naturalOrder())))
                .map(TacheResponse::fromEntity)
                .toList();
        return r;
    }

    // ── getters ───────────────────────────────────────────────────────────────────
    public Long getId()                    { return id; }
    public String getNom()                 { return nom; }
    public String getDesignation()         { return designation; }
    public String getDescription()         { return description; }
    public String getStatus()              { return status; }
    public LocalDate getDateDebut()        { return dateDebut; }
    public LocalDate getDateFin()          { return dateFin; }
    public String getResponsable()         { return responsable; }
    public Double getBudget()              { return budget; }
    public List<TacheResponse> getTaches() { return taches; }

    // ── setters ───────────────────────────────────────────────────────────────────
    public void setId(Long id)                         { this.id = id; }
    public void setNom(String nom)                     { this.nom = nom; }
    public void setDesignation(String designation)     { this.designation = designation; }
    public void setDescription(String description)     { this.description = description; }
    public void setStatus(String status)               { this.status = status; }
    public void setDateDebut(LocalDate dateDebut)      { this.dateDebut = dateDebut; }
    public void setDateFin(LocalDate dateFin)          { this.dateFin = dateFin; }
    public void setResponsable(String responsable)     { this.responsable = responsable; }
    public void setBudget(Double budget)               { this.budget = budget; }
    public void setTaches(List<TacheResponse> taches)  { this.taches = taches; }
}