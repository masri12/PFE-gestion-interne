package com.pfe.projet.Reunions;

import jakarta.persistence.*;
import lombok.*;

import java.util.Date;
import java.util.List;

@Entity
@Table(name = "réunion")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Reunion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titre;

    @Column(columnDefinition = "TEXT")
    private String description;

    private Date date;
    private String heure;
    private String lieu;

    @Column(columnDefinition = "TEXT")
    private String pv;

    @Enumerated(EnumType.STRING)
    private TypeReunion type;

    private Long clientId;
    private Date dateFin;
    private String heureFin;
    private String dureePrevue;
    private String dureeReelle;

    private Boolean actionMiseEnPlace;

    @Column(columnDefinition = "TEXT")
    private String descriptionAction;

    private Date dateAction;
    private Long responsableActionId;
    private Boolean clotureAction;
    private Date dateCloture;

    @ElementCollection
    @CollectionTable(name = "réunion_users", joinColumns = @JoinColumn(name = "réunion_id"))
    @Column(name = "user_id")
    private List<Long> userIds;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String documents;
}