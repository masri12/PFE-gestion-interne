package com.pfe.projet.Routine;

import com.pfe.projet.exception.RoutineNotFoundException;
import com.pfe.projet.user.UserClient;
import com.pfe.projet.user.UserResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

import static java.lang.String.format;

// CORRECTIONS :
// - @RequiredArgsConstructor : injection via constructeur (fini @Autowired)
// - existsById : utilise repository.existsById() au lieu de findById().isPresent()
// - @Slf4j pour les logs
@Service
@RequiredArgsConstructor
@Slf4j
public class RoutineService {

    private final RoutineRepository repository;
    private final RoutineMapper mapper;
    private final UserClient userClient;
    private final EmailNotificationService emailNotificationService;

    public Long createRoutine(RoutineRequest request) {
        Routine saved = repository.save(mapper.toRoutine(request));
        List<String> emails = new ArrayList<>();
        if (request.userId() != null) {
            userClient.findUserById(request.userId().toString()).ifPresent(u -> {
                if (u.email() != null) emails.add(u.email());
            });
        }
        emailNotificationService.notifyRoutineCreated(saved, emails);
        return saved.getId();
    }

    public void updateRoutine(Long id, RoutineRequest request) {
        Routine routine = repository.findById(id)
                .orElseThrow(() -> new RoutineNotFoundException(
                        format("Cannot update routine: No routine found with ID :: %s", id)
                ));
        mergeRoutine(routine, request);
        repository.save(routine);
        List<String> emails = new ArrayList<>();
        Long userId = request.userId() != null ? request.userId() : routine.getUserId();
        if (userId != null) {
            userClient.findUserById(userId.toString()).ifPresent(u -> {
                if (u.email() != null) emails.add(u.email());
            });
        }
        emailNotificationService.notifyRoutineUpdated(routine, emails);
    }

    public List<UserResponse> loadResponsableForRoutine(List<Long> routineIds) {
        List<UserResponse> responsables = new ArrayList<>();
        for (Long routineId : routineIds) {
            repository.findById(routineId).ifPresent(routine -> {
                Long userId = routine.getUserId();
                if (userId != null) {
                    userClient.findUserById(userId.toString()).ifPresent(responsables::add);
                }
            });
        }
        return responsables;
    }

    public List<RoutineResponse> findAllRoutines() {
        return repository.findAll().stream()
                .map(routine -> {
                    UserResponse user = null;
                    if (routine.getUserId() != null) {
                        user = userClient.findUserById(routine.getUserId().toString()).orElse(null);
                    }
                    return new RoutineResponse(
                            routine.getId(), routine.getNom(), routine.getDescription(),
                            routine.getDateDebut(), routine.getDateFin(), routine.getStatut(),
                            routine.getUserId(), user, routine.getClientId(), routine.getProjet(),
                            routine.getDocuments()
                    );
                })
                .collect(Collectors.toList());
    }

    // CORRECTION : utilise repository.existsById() directement
    public boolean existsById(Long routineId) {
        return repository.existsById(routineId);
    }

    public RoutineResponse findById(Long routineId) {
        Routine routine = repository.findById(routineId)
                .orElseThrow(() -> new RoutineNotFoundException(
                        format("No routine found with ID:: %s", routineId)
                ));
        UserResponse user = null;
        if (routine.getUserId() != null) {
            user = userClient.findUserById(routine.getUserId().toString()).orElse(null);
        }
        return new RoutineResponse(
                routine.getId(), routine.getNom(), routine.getDescription(),
                routine.getDateDebut(), routine.getDateFin(), routine.getStatut(),
                routine.getUserId(), user, routine.getClientId(), routine.getProjet(),
                routine.getDocuments()
        );
    }

    public void deleteRoutine(Long routineId) {
        Routine routine = repository.findById(routineId)
                .orElseThrow(() -> new RoutineNotFoundException(
                        format("No routine found with ID:: %s", routineId)
                ));
        List<String> emails = new ArrayList<>();
        if (routine.getUserId() != null) {
            userClient.findUserById(routine.getUserId().toString()).ifPresent(u -> {
                if (u.email() != null) emails.add(u.email());
            });
        }
        repository.deleteById(routineId);
        emailNotificationService.notifyRoutineDeleted(routine, emails);
    }

    public void updateStatus(Long id, String statut) {
        Routine routine = repository.findById(id)
                .orElseThrow(() -> new RoutineNotFoundException(
                        format("No routine found with ID:: %s", id)
                ));
        try {
            routine.setStatut(StatutRoutine.valueOf(statut));
        } catch (IllegalArgumentException e) {
            log.warn("Valeur de statut invalide : {}", statut);
            throw e;
        }
        repository.save(routine);
    }

    public void updateUserId(Long routineId, Long userId) {
        Routine routine = repository.findById(routineId)
                .orElseThrow(() -> new RoutineNotFoundException(
                        format("No routine found with ID:: %s", routineId)
                ));
        routine.setUserId(userId);
        repository.save(routine);
    }

    public void addDocumentToRoutine(Long routineId, MultipartFile file) throws IOException {
        Routine routine = repository.findById(routineId)
                .orElseThrow(() -> new RoutineNotFoundException(
                        format("No routine found with ID:: %s", routineId)
                ));
        String encodedFile = Base64.getEncoder().encodeToString(file.getBytes());
        String existing = routine.getDocuments();
        routine.setDocuments(existing == null ? encodedFile : existing + ";" + encodedFile);
        repository.save(routine);
    }

    public String getDocuments(Long routineId) {
        return repository.findById(routineId)
                .map(Routine::getDocuments)
                .orElse(null);
    }

    private void mergeRoutine(Routine routine, RoutineRequest request) {
        if (request.nom() != null && !request.nom().isBlank()) routine.setNom(request.nom());
        if (request.description() != null && !request.description().isBlank()) routine.setDescription(request.description());
        if (request.dateDebut() != null) routine.setDateDebut(request.dateDebut());
        if (request.dateFin() != null) routine.setDateFin(request.dateFin());
        if (request.statut() != null && !request.statut().isBlank()) {
            try {
                routine.setStatut(StatutRoutine.valueOf(request.statut()));
            } catch (IllegalArgumentException e) {
                log.warn("Valeur de statut invalide : {}", request.statut());
            }
        }
        if (request.userId() != null) routine.setUserId(request.userId());
        if (request.clientId() != null) routine.setClientId(request.clientId());
        if (request.projet() != null && !request.projet().isBlank()) routine.setProjet(request.projet());
    }
}
