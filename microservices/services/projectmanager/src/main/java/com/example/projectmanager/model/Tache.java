package com.example.projectmanager.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "taches")
public class Tache {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = true, length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = true, length = 30)
    private TacheStatut statut = TacheStatut.EN_ATTENTE;

    @Enumerated(EnumType.STRING)
    @Column(name = "priorite", nullable = true, length = 20)
    private TachePriority priorite = TachePriority.NORMALE;

    @Column(nullable = true)
    private LocalDate dateDebut;

    @Column(nullable = true)
    private LocalDate dateFin;

    @Column(nullable = true)
    private String ajoutePar;

    @Column(nullable = false)
    private boolean terminee = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    @JsonBackReference
    private Project project;

    public Tache() {}

    public Long getId()              { return id; }
    public String getNom()           { return nom; }
    public String getDescription()   { return description; }
    public TacheStatut getStatut()   { return statut; }
    public TachePriority getPriorite() { return priorite; }
    public LocalDate getDateDebut()  { return dateDebut; }
    public LocalDate getDateFin()    { return dateFin; }
    public String getAjoutePar()     { return ajoutePar; }
    public boolean isTerminee()      { return terminee; }
    public Project getProject()      { return project; }

    public void setId(Long id)                   { this.id = id; }
    public void setNom(String nom)               { this.nom = nom; }
    public void setDescription(String description) { this.description = description; }
    public void setStatut(TacheStatut statut)    { this.statut = statut; }
    public void setPriorite(TachePriority priorite) { this.priorite = priorite; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }
    public void setDateFin(LocalDate dateFin)    { this.dateFin = dateFin; }
    public void setAjoutePar(String ajoutePar)   { this.ajoutePar = ajoutePar; }
    public void setTerminee(boolean terminee)    { this.terminee = terminee; }
    public void setProject(Project project)      { this.project = project; }
}