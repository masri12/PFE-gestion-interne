package com.example.projectmanager.service;

import com.example.projectmanager.model.Project;
import com.example.projectmanager.model.ProjectStatus;
import com.example.projectmanager.model.Tache;
import com.example.projectmanager.repository.ProjectRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

@Service
public class ProjectImportService {

    private final ProjectRepository repository;
    private final ProjectNotificationService notificationService;

    public ProjectImportService(ProjectRepository repository, ProjectNotificationService notificationService) {
        this.repository = repository;
        this.notificationService = notificationService;
    }

    public int importCsv(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Le fichier CSV est vide.");
        }

        try (
                Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
                CSVParser csvParser = new CSVParser(
                        reader,
                        CSVFormat.DEFAULT.builder()
                                .setHeader()
                                .setSkipHeaderRecord(true)
                                .setTrim(true)
                                .build()
                )
        ) {
            Map<String, Integer> headers = csvParser.getHeaderMap();

            if (headers.containsKey("taches")) {
                return importOldFormat(csvParser);
            }

            if (headers.containsKey("tache_nom")
                    && headers.containsKey("date_debut")
                    && headers.containsKey("date_fin")
                    && headers.containsKey("ajoute_par")
                    && headers.containsKey("project_date_debut")
                    && headers.containsKey("project_date_fin")) {
                return importRowTaskFormat(csvParser);
            }

            throw new IllegalArgumentException(
                    "Format CSV invalide. Colonnes attendues : " +
                            "[nom, designation, status, taches] " +
                            "ou [nom, designation, status, project_date_debut, project_date_fin, tache_nom, date_debut, date_fin, ajoute_par]."
            );
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de l'import CSV : " + e.getMessage(), e);
        }
    }

    private int importOldFormat(CSVParser csvParser) {
        List<Project> projects = new ArrayList<>();

        for (CSVRecord record : csvParser) {
            if (isBlankRecord(record)) {
                continue;
            }

            Project project = new Project();
            project.setNom(getRequiredValue(record, "nom"));
            project.setDesignation(getRequiredValue(record, "designation"));
            project.setStatus(parseStatus(getRequiredValue(record, "status")));
            project.setDateDebut(LocalDate.parse(getRequiredValue(record, "project_date_debut")));
            project.setDateFin(LocalDate.parse(getRequiredValue(record, "project_date_fin")));
            project.setTaches(parseTachesColumn(getRequiredValue(record, "taches")));

            validateProject(project);
            projects.add(project);
        }

        List<Project> savedProjects = repository.saveAllAndFlush(projects);

        for (Project saved : savedProjects) {
            notificationService.notifyProjectCreated(saved);
        }

        return savedProjects.size();
    }

    private int importRowTaskFormat(CSVParser csvParser) {
        Map<String, Project> projectMap = new LinkedHashMap<>();

        for (CSVRecord record : csvParser) {
            if (isBlankRecord(record)) {
                continue;
            }

            String nom = getRequiredValue(record, "nom");
            String designation = getRequiredValue(record, "designation");
            ProjectStatus status = parseStatus(getRequiredValue(record, "status"));
            LocalDate projectDateDebut = LocalDate.parse(getRequiredValue(record, "project_date_debut"));
            LocalDate projectDateFin = LocalDate.parse(getRequiredValue(record, "project_date_fin"));

            String key = nom.trim() + "|" + designation.trim() + "|" + status.name() + "|" + projectDateDebut + "|" + projectDateFin;

            Project project = projectMap.computeIfAbsent(key, k -> {
                Project p = new Project();
                p.setNom(nom.trim());
                p.setDesignation(designation.trim());
                p.setStatus(status);
                p.setDateDebut(projectDateDebut);
                p.setDateFin(projectDateFin);
                return p;
            });

            Tache tache = new Tache();
            tache.setNom(getRequiredValue(record, "tache_nom"));
            tache.setDateDebut(LocalDate.parse(getRequiredValue(record, "date_debut")));
            tache.setDateFin(LocalDate.parse(getRequiredValue(record, "date_fin")));
            tache.setAjoutePar(getRequiredValue(record, "ajoute_par"));

            project.addTache(tache);
        }

        List<Project> projects = new ArrayList<>(projectMap.values());

        for (Project project : projects) {
            validateProject(project);
            project.getTaches().sort(Comparator.comparing(Tache::getDateDebut));
        }

        List<Project> savedProjects = repository.saveAllAndFlush(projects);

        for (Project saved : savedProjects) {
            notificationService.notifyProjectCreated(saved);
        }

        return savedProjects.size();
    }

    private List<Tache> parseTachesColumn(String tachesValue) {
        List<Tache> taches = new ArrayList<>();

        String[] rawTaches = tachesValue.split(";");
        for (String rawTache : rawTaches) {
            String value = rawTache.trim();
            if (value.isEmpty()) {
                continue;
            }

            String[] parts = value.split("\\|");
            if (parts.length != 4) {
                throw new IllegalArgumentException(
                        "Format de tâche invalide. Utiliser: NOM|DATE_DEBUT|DATE_FIN|AJOUTE_PAR"
                );
            }

            Tache tache = new Tache();
            tache.setNom(parts[0].trim());
            tache.setDateDebut(LocalDate.parse(parts[1].trim()));
            tache.setDateFin(LocalDate.parse(parts[2].trim()));
            tache.setAjoutePar(parts[3].trim());

            taches.add(tache);
        }

        if (taches.isEmpty()) {
            throw new IllegalArgumentException("Chaque projet importé doit contenir au moins une tâche.");
        }

        taches.sort(Comparator.comparing(Tache::getDateDebut));
        return taches;
    }

    private void validateProject(Project project) {
        if (project.getNom() == null || project.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom du projet est obligatoire.");
        }

        if (project.getDesignation() == null || project.getDesignation().isBlank()) {
            throw new IllegalArgumentException("La désignation est obligatoire.");
        }

        if (project.getStatus() == null) {
            throw new IllegalArgumentException("Le status du projet est obligatoire.");
        }

        if (project.getDateDebut() == null || project.getDateFin() == null) {
            throw new IllegalArgumentException("Les dates du projet sont obligatoires.");
        }

        if (project.getDateDebut().isAfter(project.getDateFin())) {
            throw new IllegalArgumentException("La date de début du projet doit être inférieure ou égale à la date de fin.");
        }

        if (project.getTaches() == null || project.getTaches().isEmpty()) {
            throw new IllegalArgumentException("Le projet doit contenir au moins une tâche.");
        }

        for (Tache tache : project.getTaches()) {
            if (tache.getNom() == null || tache.getNom().isBlank()) {
                throw new IllegalArgumentException("Le nom de chaque tâche est obligatoire.");
            }

            if (tache.getDateDebut() == null || tache.getDateFin() == null) {
                throw new IllegalArgumentException("Les dates de chaque tâche sont obligatoires.");
            }

            if (tache.getDateDebut().isAfter(tache.getDateFin())) {
                throw new IllegalArgumentException("Date invalide pour la tâche : " + tache.getNom());
            }

            if (tache.getDateDebut().isBefore(project.getDateDebut()) || tache.getDateFin().isAfter(project.getDateFin())) {
                throw new IllegalArgumentException("Les dates de la tâche '" + tache.getNom() + "' doivent être comprises dans l'intervalle du projet.");
            }

            if (tache.getAjoutePar() == null || tache.getAjoutePar().isBlank()) {
                throw new IllegalArgumentException("Le champ ajoutePar est obligatoire pour chaque tâche.");
            }

            tache.setProject(project);
        }
    }

    private ProjectStatus parseStatus(String rawStatus) {
        try {
            return ProjectStatus.valueOf(rawStatus.trim().toUpperCase());
        } catch (Exception e) {
            throw new IllegalArgumentException("Status invalide : " + rawStatus);
        }
    }

    private String getRequiredValue(CSVRecord record, String columnName) {
        String value = record.get(columnName);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "La colonne '" + columnName + "' est vide à la ligne " + record.getRecordNumber()
            );
        }
        return value.trim();
    }

    private boolean isBlankRecord(CSVRecord record) {
        return record.stream().allMatch(value -> value == null || value.trim().isEmpty());
    }
}