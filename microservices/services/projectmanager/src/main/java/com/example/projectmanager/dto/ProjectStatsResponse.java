package com.example.projectmanager.dto;

public class ProjectStatsResponse {

    private long total;
    // Valeurs frontend
    private long enAttente;
    private long enCours;
    private long termine;
    private long annule;
    // Valeurs legacy (rétrocompatibilité)
    private long demarrage;
    private long bloque;
    private long cloture;

    public ProjectStatsResponse() {
    }

    public ProjectStatsResponse(long total,
                                long enAttente, long enCours, long termine, long annule,
                                long demarrage, long bloque, long cloture) {
        this.total     = total;
        this.enAttente = enAttente;
        this.enCours   = enCours;
        this.termine   = termine;
        this.annule    = annule;
        this.demarrage = demarrage;
        this.bloque    = bloque;
        this.cloture   = cloture;
    }

    public long getTotal()     { return total; }
    public long getEnAttente() { return enAttente; }
    public long getEnCours()   { return enCours; }
    public long getTermine()   { return termine; }
    public long getAnnule()    { return annule; }
    public long getDemarrage() { return demarrage; }
    public long getBloque()    { return bloque; }
    public long getCloture()   { return cloture; }

    public void setTotal(long total)         { this.total = total; }
    public void setEnAttente(long enAttente) { this.enAttente = enAttente; }
    public void setEnCours(long enCours)     { this.enCours = enCours; }
    public void setTermine(long termine)     { this.termine = termine; }
    public void setAnnule(long annule)       { this.annule = annule; }
    public void setDemarrage(long demarrage) { this.demarrage = demarrage; }
    public void setBloque(long bloque)       { this.bloque = bloque; }
    public void setCloture(long cloture)     { this.cloture = cloture; }
}