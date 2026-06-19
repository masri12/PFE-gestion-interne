package com.pfe.projet.Reunions;

import com.pfe.projet.exception.ReunionNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

// CORRECTIONS :
// - @RequiredArgsConstructor : injection uniquement via constructeur (fini @Autowired sur champ)
// - @Slf4j : logger SLF4J au lieu de System.out.println
// - KafkaProducerService utilisé pour tous les envois Kafka (suppression du kafkaTemplate direct)
// - Typo corrigé : existisById → existsById
// - mapper.toReunion() utilisé pour créer l'entité (suppression du constructeur Reunion(ReunionRequest))
@Service
@RequiredArgsConstructor
@Slf4j
public class ReunionService {

    private final ReunionRepository repository;
    private final ReunionMapper mapper;
    private final UserService userService;
    private final KafkaProducerService kafkaProducerService;
    private final AsyncNotificationService asyncNotificationService;

    @Transactional
    public Long createReunion(ReunionRequest request) {
        if (request.userIds() != null && !request.userIds().isEmpty()) {
            for (Long userId : request.userIds()) {
                List<Reunion> conflicts = repository.findByUserIdAndDateAndHeure(userId, request.date(), request.heure());
                if (!conflicts.isEmpty()) {
                    throw new IllegalStateException("Conflit d'horaire pour l'utilisateur ID: " + userId);
                }
            }
        }

        Reunion reunion = mapper.toReunion(request);
        Reunion savedReunion = repository.save(reunion);

        // Notifications et email dans un bean séparé (@Async réel via proxy Spring)
        asyncNotificationService.sendCreationNotifications(savedReunion, request.userIds(), request.date());

        return savedReunion.getId();
    }

    public void updateReunion(ReunionRequest request) {
        Reunion reunion = repository.findById(request.id())
                .orElseThrow(() -> new ReunionNotFoundException(
                        "Cannot update reunion: No reunion found with ID :: " + request.id()
                ));

        mergeReunion(reunion, request);
        repository.save(reunion);

        asyncNotificationService.sendUpdateNotifications(reunion, request);
    }

    public List<ReunionResponse> findAllReunions() {
        return repository.findAll()
                .stream()
                .map(mapper::fromReunion)
                .collect(Collectors.toList());
    }

    public ReunionResponse findById(Long reunionId) {
        return repository.findById(reunionId)
                .map(mapper::fromReunion)
                .orElseThrow(() -> new ReunionNotFoundException(
                        "No reunion found with ID :: " + reunionId
                ));
    }

    public Optional<Reunion> getReunionById(Long id) {
        return repository.findById(id);
    }

    // CORRECTION : typo corrigé existisById → existsById
    public boolean existsById(Long reunionId) {
        return repository.existsById(reunionId);
    }

    public void deleteReunion(Long reunionId) {
        Reunion reunion = repository.findById(reunionId)
                .orElseThrow(() -> new ReunionNotFoundException("No reunion found with ID :: " + reunionId));
        List<Long> userIds = reunion.getUserIds();
        repository.deleteById(reunionId);
        asyncNotificationService.sendDeletionEmail(reunion, userIds);
    }

    public List<Reunion> findReunionByUserId(Long userId) {
        return repository.findByUserId(userId);
    }

    public List<String> getParticipantsFullNamesByReunionId(Long reunionId) {
        Reunion reunion = repository.findById(reunionId)
                .orElseThrow(() -> new ReunionNotFoundException("Réunion introuvable avec l'ID : " + reunionId));

        return reunion.getUserIds().stream()
                .map(userId -> {
                    UserResponse user = userService.getUserById(userId);
                    return user.getNom() + " " + user.getPrenom();
                })
                .collect(Collectors.toList());
    }

    public void updateParticipants(Long reunionId, List<Long> userIds) {
        Reunion reunion = repository.findById(reunionId)
                .orElseThrow(() -> new ReunionNotFoundException("Réunion introuvable avec l'ID : " + reunionId));
        reunion.setUserIds(userIds);
        repository.save(reunion);
    }

    public void addDocumentToReunion(Long reunionId, MultipartFile file) throws IOException {
        Reunion reunion = repository.findById(reunionId)
                .orElseThrow(() -> new ReunionNotFoundException("Réunion introuvable avec l'ID : " + reunionId));

        String encodedFile = Base64.getEncoder().encodeToString(file.getBytes());
        String existing = reunion.getDocuments();
        reunion.setDocuments(existing == null ? encodedFile : existing + ";" + encodedFile);
        repository.save(reunion);
    }

    private void mergeReunion(Reunion reunion, ReunionRequest request) {
        if (request.titre() != null && !request.titre().isBlank()) reunion.setTitre(request.titre());
        if (request.description() != null && !request.description().isBlank()) reunion.setDescription(request.description());
        if (request.date() != null) reunion.setDate(request.date());
        if (request.heure() != null && !request.heure().isBlank()) reunion.setHeure(request.heure());
        if (request.lieu() != null && !request.lieu().isBlank()) reunion.setLieu(request.lieu());
        if (request.pv() != null && !request.pv().isBlank()) reunion.setPv(request.pv());
        if (request.documents() != null) reunion.setDocuments(request.documents());
        if (request.userIds() != null) reunion.setUserIds(request.userIds());
        if (request.type() != null) reunion.setType(request.type());
        if (request.clientId() != null) reunion.setClientId(request.clientId());
        if (request.dateFin() != null) reunion.setDateFin(request.dateFin());
        if (request.heureFin() != null) reunion.setHeureFin(request.heureFin());
        if (request.dureePrevue() != null) reunion.setDureePrevue(request.dureePrevue());
        if (request.dureeReelle() != null) reunion.setDureeReelle(request.dureeReelle());
        if (request.actionMiseEnPlace() != null) reunion.setActionMiseEnPlace(request.actionMiseEnPlace());
        if (request.descriptionAction() != null && !request.descriptionAction().isBlank()) reunion.setDescriptionAction(request.descriptionAction());
        if (request.dateAction() != null) reunion.setDateAction(request.dateAction());
        if (request.responsableActionId() != null) reunion.setResponsableActionId(request.responsableActionId());
        if (request.clotureAction() != null) reunion.setClotureAction(request.clotureAction());
        if (request.dateCloture() != null) reunion.setDateCloture(request.dateCloture());
    }

}