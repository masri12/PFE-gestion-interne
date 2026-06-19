package com.example.projectmanager.model;

public enum ProjectStatus {
    // Valeurs frontend (nouvelles)
    EN_ATTENTE,
    EN_COURS,
    TERMINE,
    ANNULE,
    // Valeurs existantes (rétrocompatibilité avec les données déjà en base)
    DEMARRAGE,
    BLOQUE,
    CLOTURE
}