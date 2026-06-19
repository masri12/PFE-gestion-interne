package com.example.projectmanager.service;

import com.example.projectmanager.dto.*;
import com.example.projectmanager.model.Project;
import com.example.projectmanager.model.ProjectStatus;
import com.example.projectmanager.model.Tache;
import com.example.projectmanager.model.TachePriority;
import com.example.projectmanager.model.TacheStatut;
import com.example.projectmanager.repository.ProjectRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProjectService {

    private final ProjectRepository repository;
    private final ProjectNotificationService notificationService;

    public ProjectService(ProjectRepository repository,
                          ProjectNotificationService notificationService) {
        this.repository = repository;
        this.notificationService = notificationService;
    }

    // ── CRUD ─────────────────────────────────────────────

    public ProjectResponse create(ProjectRequest request) {
        Project project = new Project();
        applyRequestToProject(project, request);

        if (request.getTaches() != null && !request.getTaches().isEmpty()) {
            for (Tache t : buildTachesFromRequest(request.getTaches())) {
                project.addTache(t);
            }
        }

        validateProject(project);
        Project saved = repository.saveAndFlush(project);
        notificationService.notifyProjectCreated(saved);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> findAll() {
        return repository.findAllWithTaches()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Project> findAllEntities() {
        return repository.findAllWithTaches();
    }

    @Transactional(readOnly = true)
    public ProjectResponse findById(Long id) {
        return toResponse(findEntityById(id));
    }

    @Transactional(readOnly = true)
    public Project findEntityWithTaches(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Projet introuvable avec id=" + id));
    }

    public ProjectResponse update(Long id, ProjectRequest request) {
        Project existing = findEntityById(id);

        applyRequestToProject(existing, request);

        if (request.getTaches() != null) {
            syncTaches(existing, request.getTaches());
        }

        validateProject(existing);

        Project saved = repository.saveAndFlush(existing);
        notificationService.notifyProjectUpdated(saved);

        return toResponse(repository.findById(saved.getId()).orElse(saved));
    }

    public void delete(Long id) {
        Project project = findEntityById(id);
        repository.delete(project);
        notificationService.notifyProjectDeleted(project);
    }

    // ── Tâches ───────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<TacheResponse> getTachesByProject(Long projectId) {
        Project project = findEntityById(projectId);

        return project.getTaches().stream()
                .sorted(Comparator.comparing(
                        Tache::getDateDebut,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .map(TacheResponse::fromEntity)
                .toList();
    }

    public TacheResponse addTache(Long projectId, TacheRequest request) {

        if (request.getTitre() == null || request.getTitre().isBlank()) {
            throw new IllegalArgumentException("Le titre de la tâche est obligatoire.");
        }

        Project project = findEntityById(projectId);

        Tache tache = new Tache();
        tache.setNom(request.getTitre());
        tache.setDescription(request.getDescription());

        tache.setStatut(request.getStatut() != null
                ? request.getStatut()
                : TacheStatut.EN_ATTENTE);

        tache.setPriorite(request.getPriorite() != null
                ? request.getPriorite()
                : TachePriority.NORMALE);

        tache.setDateDebut(
                request.getDateDebut() != null
                        ? request.getDateDebut()
                        : (project.getDateDebut() != null
                        ? project.getDateDebut()
                        : LocalDate.now())
        );

        tache.setDateFin(
                request.getDateFin() != null
                        ? request.getDateFin()
                        : (project.getDateFin() != null
                        ? project.getDateFin()
                        : LocalDate.now().plusDays(7))
        );

        tache.setAjoutePar("Utilisateur");
        tache.setTerminee(false);

        project.addTache(tache);
        repository.saveAndFlush(project);

        notificationService.notifyTacheAdded(project, tache);

        return TacheResponse.fromEntity(tache);
    }

    // ── Search ───────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<ProjectResponse> searchByName(String nom) {
        return repository.findByNomContainingIgnoreCaseWithTaches(nom)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> searchByStatus(ProjectStatus status) {
        return repository.findByStatusWithTaches(status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> filter(String nom, ProjectStatus status, Integer month, Integer year) {

        validateMonthYear(month, year);

        return repository.findAllWithTaches().stream()
                .filter(p -> matchesNom(p, nom))
                .filter(p -> matchesStatus(p, status))
                .filter(p -> matchesMonth(p, month))
                .filter(p -> matchesYear(p, year))
                .map(this::toResponse)
                .toList();
    }

    // ── Stats ────────────────────────────────────────────

    @Transactional(readOnly = true)
    public ProjectStatsResponse getStats() {

        List<Project> projects = repository.findAll();

        return new ProjectStatsResponse(
                projects.size(),
                count(projects, ProjectStatus.EN_ATTENTE),
                count(projects, ProjectStatus.EN_COURS),
                count(projects, ProjectStatus.TERMINE),
                count(projects, ProjectStatus.ANNULE),
                count(projects, ProjectStatus.DEMARRAGE),
                count(projects, ProjectStatus.BLOQUE),
                count(projects, ProjectStatus.CLOTURE)
        );
    }

    @Transactional(readOnly = true)
    public List<ProjectMonthlyCountResponse> getMonthlyStats() {

        Map<String, Long> grouped = repository.findAllWithTaches().stream()
                .map(Project::getDateDebut)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(
                        date -> date.getYear() + "-" + String.format("%02d", date.getMonthValue()),
                        TreeMap::new,
                        Collectors.counting()
                ));

        List<ProjectMonthlyCountResponse> result = new ArrayList<>();

        for (Map.Entry<String, Long> entry : grouped.entrySet()) {
            String[] parts = entry.getKey().split("-");

            result.add(new ProjectMonthlyCountResponse(
                    Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]),
                    entry.getValue()
            ));
        }

        return result;
    }

    // ── Import ───────────────────────────────────────────

    public int importExternalProjects(List<Project> projects) {

        if (projects == null || projects.isEmpty()) {
            throw new IllegalArgumentException("Aucun projet à importer.");
        }

        projects.forEach(p -> {
            if (p.getDesignation() == null) {
                p.setDesignation(p.getNom());
            }
        });

        List<Project> saved = repository.saveAllAndFlush(projects);
        saved.forEach(notificationService::notifyProjectCreated);

        return saved.size();
    }

    // ── Helpers ──────────────────────────────────────────

    private void applyRequestToProject(Project project, ProjectRequest request) {
        project.setNom(request.getNom());
        project.setDesignation(request.resolveDesignation());
        project.setStatus(request.getStatus());
        project.setDateDebut(request.getDateDebut());
        project.setDateFin(request.getDateFin());
        project.setBudget(request.getBudget());
        project.setResponsable(request.getResponsable());
    }

    private void validateProject(Project project) {

        if (project.getNom() == null || project.getNom().isBlank()) {
            throw new IllegalArgumentException("Nom obligatoire.");
        }

        if (project.getStatus() == null) {
            throw new IllegalArgumentException("Statut obligatoire.");
        }

        if (project.getDateDebut() != null && project.getDateFin() != null &&
                project.getDateDebut().isAfter(project.getDateFin())) {
            throw new IllegalArgumentException("Date invalide.");
        }

        if (project.getDesignation() == null) {
            project.setDesignation(project.getNom());
        }
    }

    private Project findEntityById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Projet introuvable avec id=" + id));
    }

    private List<Tache> buildTachesFromRequest(List<TacheRequest> tacheRequests) {

        List<Tache> taches = new ArrayList<>();

        for (TacheRequest req : tacheRequests) {
            Tache tache = new Tache();
            tache.setId(req.getId());
            tache.setNom(req.getTitre());
            tache.setDescription(req.getDescription());
            tache.setStatut(req.getStatut() != null ? req.getStatut() : TacheStatut.EN_ATTENTE);
            tache.setPriorite(req.getPriorite() != null ? req.getPriorite() : TachePriority.NORMALE);
            tache.setDateDebut(req.getDateDebut());
            tache.setDateFin(req.getDateFin());
            tache.setAjoutePar(req.getAjoutePar() != null ? req.getAjoutePar() : "Utilisateur");
            tache.setTerminee(false);
            taches.add(tache);
        }

        return taches;
    }

    private void syncTaches(Project project, List<TacheRequest> incoming) {

        Map<Long, Tache> existing = project.getTaches().stream()
                .filter(t -> t.getId() != null)
                .collect(Collectors.toMap(Tache::getId, t -> t));

        List<Tache> updated = new ArrayList<>();

        for (TacheRequest req : incoming) {

            Tache tache = (req.getId() != null && existing.containsKey(req.getId()))
                    ? existing.get(req.getId())
                    : new Tache();

            tache.setNom(req.getTitre());
            tache.setDescription(req.getDescription());
            if (req.getStatut() != null) tache.setStatut(req.getStatut());
            if (req.getPriorite() != null) tache.setPriorite(req.getPriorite());
            tache.setDateDebut(req.getDateDebut());
            tache.setDateFin(req.getDateFin());
            tache.setAjoutePar(req.getAjoutePar() != null ? req.getAjoutePar() : "Utilisateur");
            tache.setProject(project);

            updated.add(tache);
        }

        project.getTaches().clear();
        updated.forEach(project::addTache);
    }

    private long count(List<Project> projects, ProjectStatus status) {
        return projects.stream().filter(p -> p.getStatus() == status).count();
    }

    private boolean matchesNom(Project p, String nom) {
        return nom == null || nom.isBlank() ||
                (p.getNom() != null && p.getNom().toLowerCase().contains(nom.toLowerCase()));
    }

    private boolean matchesStatus(Project p, ProjectStatus status) {
        return status == null || p.getStatus() == status;
    }

    private boolean matchesMonth(Project p, Integer month) {
        return month == null ||
                (p.getDateDebut() != null && p.getDateDebut().getMonthValue() == month);
    }

    private boolean matchesYear(Project p, Integer year) {
        return year == null ||
                (p.getDateDebut() != null && p.getDateDebut().getYear() == year);
    }

    private void validateMonthYear(Integer month, Integer year) {
        if (month != null && (month < 1 || month > 12))
            throw new IllegalArgumentException("Mois invalide.");
        if (year != null && year < 1)
            throw new IllegalArgumentException("Année invalide.");
    }

    private ProjectResponse toResponse(Project project) {
        return ProjectResponse.fromEntity(project);
    }
}

