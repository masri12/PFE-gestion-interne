package com.example.projectmanager.dto;

import com.example.projectmanager.model.Tache;

import java.time.LocalDate;

public class TacheResponse {

    private Long id;
    private String nom;          // titre de la tâche
    private String description;
    private String statut;       // TacheStatut.name()
    private String priorite;     // TachePriority.name()
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private String ajoutePar;
    private boolean terminee;

    public TacheResponse() {}

    public static TacheResponse fromEntity(Tache t) {
        TacheResponse r = new TacheResponse();
        r.id          = t.getId();
        r.nom         = t.getNom();
        r.description = t.getDescription();
        r.statut      = t.getStatut()   != null ? t.getStatut().name()   : "EN_ATTENTE";
        r.priorite    = t.getPriorite() != null ? t.getPriorite().name() : "NORMALE";
        r.dateDebut   = t.getDateDebut();
        r.dateFin     = t.getDateFin();
        r.ajoutePar   = t.getAjoutePar();
        r.terminee    = t.isTerminee();
        return r;
    }

    public Long getId()           { return id; }
    public String getNom()        { return nom; }
    public String getDescription() { return description; }
    public String getStatut()     { return statut; }
    public String getPriorite()   { return priorite; }
    public LocalDate getDateDebut() { return dateDebut; }
    public LocalDate getDateFin() { return dateFin; }
    public String getAjoutePar()  { return ajoutePar; }
    public boolean isTerminee()   { return terminee; }

    public void setId(Long id)                   { this.id = id; }
    public void setNom(String nom)               { this.nom = nom; }
    public void setDescription(String d)         { this.description = d; }
    public void setStatut(String statut)         { this.statut = statut; }
    public void setPriorite(String priorite)     { this.priorite = priorite; }
    public void setDateDebut(LocalDate d)        { this.dateDebut = d; }
    public void setDateFin(LocalDate d)          { this.dateFin = d; }
    public void setAjoutePar(String ajoutePar)   { this.ajoutePar = ajoutePar; }
    public void setTerminee(boolean terminee)    { this.terminee = terminee; }
}
