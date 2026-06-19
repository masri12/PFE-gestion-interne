package com.pfe.projet.User;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.pfe.projet.reunion.ReunionResponse;
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserResponse {

    private Long id;
    private String nom;
    private String prenom;
    private String email;
    @JsonIgnore
    private String motDePasse;
    private String role;
    private String reunionId;
    private ReunionResponse reunion;



    public UserResponse(Long id, String nom, String prenom, String email, String motDePasse, String role,
                        String reunionId, ReunionResponse reunion) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.motDePasse = motDePasse;
        this.role = role;
        this.reunionId = reunionId;
        this.reunion = reunion;

    }
    public UserResponse(Long id, String nom, String prenom, String email, String motDePasse, String role) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.motDePasse = motDePasse;
        this.role = role;
    }
    // Getters
    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getEmail() {
        return email;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public String getRole() {
        return role;
    }



    public ReunionResponse getReunion() {
        return reunion;
    }

    public String getReunionId() {
        return reunionId;
    }




    @Override
    public String toString() {
        return "UserResponse{" +
                "id=" + id +
                ", nom='" + nom + '\'' +
                ", prenom='" + prenom + '\'' +
                ", email='" + email + '\'' +
                ", motDePasse='" + motDePasse + '\'' +
                ", role='" + role + '\'' +
                ", reunionId='" + reunionId + '\'' +
                ", reunion=" + reunion +
                '}';
    }


    public UserResponse withReunionId(String newReunionId) {
        return new UserResponse(id, nom, prenom, email, motDePasse, role, newReunionId, reunion);
    }
}
