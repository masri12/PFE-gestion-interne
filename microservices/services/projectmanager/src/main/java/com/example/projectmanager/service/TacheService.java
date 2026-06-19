package com.example.projectmanager.service;

import com.example.projectmanager.dto.TacheRequest;
import com.example.projectmanager.dto.TacheResponse;
import com.example.projectmanager.model.Tache;
import com.example.projectmanager.model.TachePriority;
import com.example.projectmanager.model.TacheStatut;
import com.example.projectmanager.repository.TacheRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TacheService {

    private final TacheRepository tacheRepository;
    private final ProjectNotificationService notificationService;

    public TacheService(TacheRepository tacheRepository,
                        ProjectNotificationService notificationService) {
        this.tacheRepository = tacheRepository;
        this.notificationService = notificationService;
    }

    public TacheResponse update(Long id, TacheRequest request) {
        Tache tache = findById(id);
        applyRequest(tache, request);
        if (tache.getStatut() == TacheStatut.TERMINE) {
            tache.setTerminee(true);
        }
        Tache saved = tacheRepository.save(tache);
        notificationService.notifyTacheUpdated(saved);
        return TacheResponse.fromEntity(saved);
    }

    public void delete(Long id) {
        Tache tache = findById(id);
        tacheRepository.delete(tache);
        notificationService.notifyTacheDeleted(tache);
    }

    public TacheResponse marquerCommeTerminee(Long id) {
        Tache tache = findById(id);
        tache.setTerminee(true);
        tache.setStatut(TacheStatut.TERMINE);
        Tache saved = tacheRepository.save(tache);
        notificationService.notifyTacheTerminee(saved);
        return TacheResponse.fromEntity(saved);
    }

    private Tache findById(Long id) {
        return tacheRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Tâche introuvable avec id=" + id));
    }

    private void applyRequest(Tache tache, TacheRequest req) {
        if (req.getTitre() != null && !req.getTitre().isBlank()) {
            tache.setNom(req.getTitre());
        }
        tache.setDescription(req.getDescription());
        tache.setStatut(req.getStatut() != null ? req.getStatut() : TacheStatut.EN_ATTENTE);
        tache.setPriorite(req.getPriorite() != null ? req.getPriorite() : TachePriority.NORMALE);
        if (req.getDateDebut() != null) tache.setDateDebut(req.getDateDebut());
        if (req.getDateFin()   != null) tache.setDateFin(req.getDateFin());
    }
}