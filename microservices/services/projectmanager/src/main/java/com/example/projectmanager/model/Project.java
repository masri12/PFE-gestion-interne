package com.example.projectmanager.model;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le nom du projet est obligatoire")
    @Column(nullable = false)
    private String nom;

    @Column(nullable = true, length = 1000)
    private String designation;

    @NotNull(message = "Le statut du projet est obligatoire")
    @Enumerated(EnumType.STRING)
    // length=50 évite le "Data truncated for column status" quand MySQL crée la colonne VARCHAR trop petite
    @Column(name = "status", nullable = false, length = 50)
    private ProjectStatus status;

    @Column(nullable = true)
    private LocalDate dateDebut;

    @Column(nullable = true)
    private LocalDate dateFin;

    @Column(nullable = true)
    private String responsable;

    @Column(nullable = true)
    private Double budget;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Valid
    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    @JsonManagedReference
    private List<Tache> taches = new ArrayList<>();

    public Project() {}

    @PrePersist
    public void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId()                  { return id; }
    public String getNom()               { return nom; }
    public String getDesignation()       { return designation; }
    public ProjectStatus getStatus()     { return status; }
    public LocalDate getDateDebut()      { return dateDebut; }
    public LocalDate getDateFin()        { return dateFin; }
    public String getResponsable()       { return responsable; }
    public Double getBudget()            { return budget; }
    public LocalDateTime getCreatedAt()  { return createdAt; }
    public LocalDateTime getUpdatedAt()  { return updatedAt; }
    public List<Tache> getTaches()       { return taches; }

    public void setId(Long id)                     { this.id = id; }
    public void setNom(String nom)                 { this.nom = nom; }
    public void setDesignation(String designation) { this.designation = designation; }
    public void setStatus(ProjectStatus status)    { this.status = status; }
    public void setDateDebut(LocalDate dateDebut)  { this.dateDebut = dateDebut; }
    public void setDateFin(LocalDate dateFin)      { this.dateFin = dateFin; }
    public void setResponsable(String responsable) { this.responsable = responsable; }
    public void setBudget(Double budget)           { this.budget = budget; }
    public void setCreatedAt(LocalDateTime v)      { this.createdAt = v; }
    public void setUpdatedAt(LocalDateTime v)      { this.updatedAt = v; }

    public void setTaches(List<Tache> taches) {
        this.taches.clear();
        if (taches != null) { taches.forEach(this::addTache); }
    }

    public void addTache(Tache tache) {
        if (tache == null) return;
        tache.setProject(this);
        this.taches.add(tache);
    }

    public void removeTache(Tache tache) {
        if (tache == null) return;
        this.taches.remove(tache);
        tache.setProject(null);
    }

    public void clearTaches() {
        taches.forEach(t -> t.setProject(null));
        this.taches.clear();
    }
}