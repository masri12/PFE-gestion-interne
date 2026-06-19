package com.pfe.projet.User;

import com.pfe.projet.exception.UserNotFoundException;
import com.pfe.projet.keycloak.KeycloakAdminService;
import com.pfe.projet.keycloak.KeycloakUserDto;
import com.pfe.projet.notifications.NotificationClient;
import com.pfe.projet.notifications.NotificationResponse;
import com.pfe.projet.reunion.ReunionResponse;
import com.pfe.projet.reunion.reunionclient;
import io.micrometer.common.util.StringUtils;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static java.lang.String.format;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository repository;
    private final UserMapper mapper;
    private final reunionclient reunionclient;
    private final NotificationClient notificationClient;
    private final KeycloakAdminService keycloakAdminService;

    @Transactional
    public List<NotificationResponse> findNotificationsByUserId(Long userId) {
        repository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(
                        format("No user found with the provided ID: %s", userId)
                ));
        try {
            return notificationClient.getNotificationsByUserId(userId);
        } catch (Exception e) {
            log.warn("Impossible de récupérer les notifications pour userId={} : {}", userId, e.getMessage());
            return new ArrayList<>();
        }
    }

    // Crée dans MySQL ET dans Keycloak
    public Long createUser(UserRequest request) {
        Long id = repository.save(mapper.toUser(request)).getId();
        try {
            keycloakAdminService.createUser(request);
        } catch (Exception e) {
            log.error("Erreur sync Keycloak à la création : {}", e.getMessage());
        }
        return id;
    }

    // Met à jour dans MySQL ET dans Keycloak
    public void updateUser(UserRequest request) {
        User user = repository.findById(request.id())
                .orElseThrow(() -> new UserNotFoundException(
                        format("Cannot update User: No User found with ID :: %s", request.id())
                ));
        mergeUser(user, request);
        repository.save(user);
        try {
            String keycloakId = keycloakAdminService.findKeycloakIdByEmail(user.getEmail());
            if (keycloakId != null) {
                keycloakAdminService.updateUser(keycloakId, request);
            }
        } catch (Exception e) {
            log.error("Erreur sync Keycloak à la mise à jour : {}", e.getMessage());
        }
    }

    // Supprime dans MySQL ET dans Keycloak
    public void deleteUser(Long userId) {
        User user = repository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(format("No user found with the provided ID: %s", userId)));
        String email = user.getEmail();
        repository.deleteById(userId);
        try {
            String keycloakId = keycloakAdminService.findKeycloakIdByEmail(email);
            if (keycloakId != null) {
                keycloakAdminService.deleteUser(keycloakId);
            }
        } catch (Exception e) {
            log.error("Erreur sync Keycloak à la suppression : {}", e.getMessage());
        }
    }

    private void mergeUser(User user, UserRequest request) {
        if (StringUtils.isNotBlank(request.nom())) user.setNom(request.nom());
        if (StringUtils.isNotBlank(request.prenom())) user.setPrenom(request.prenom());
        if (StringUtils.isNotBlank(request.motDePasse())) user.setMotDePasse(request.motDePasse());
        if (StringUtils.isNotBlank(request.email())) user.setEmail(request.email());
        if (request.role() != null) user.setRole(request.role());
        if (StringUtils.isNotBlank(request.reunionId())) user.setReunionId(request.reunionId());
    }

    public List<UserShortInfo> findAllUsersShortInfo() {
        return repository.findAll()
                .stream()
                .map(user -> new UserShortInfo(user.getId(), user.getNom(), user.getPrenom()))
                .collect(Collectors.toList());
    }

    // Retourne les users depuis Keycloak (source de vérité pour l'affichage)
    public List<KeycloakUserDto> findAllUsersFromKeycloak() {
        return keycloakAdminService.findAllUsers();
    }

    // Garde la méthode MySQL pour la compatibilité interne
    public List<UserResponse> findAllUsers() {
        return repository.findAll().stream()
                .map(user -> {
                    ReunionResponse reunion = resolveReunion(user.getReunionId());
                    return buildResponse(user, reunion);
                })
                .collect(Collectors.toList());
    }

    public boolean existsById(Long userId) {
        return repository.existsById(userId);
    }

    public UserResponse findById(Long userId) {
        User user = repository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(
                        format("No user found with the provided ID: %s", userId)
                ));
        ReunionResponse reunion = resolveReunion(user.getReunionId());
        return buildResponse(user, reunion);
    }

    public List<UserResponse> findParticipantsByReunionId(String reunionId) {
        List<User> users = repository.findByReunionId(reunionId);
        ReunionResponse reunion = resolveReunion(reunionId);
        return users.stream()
                .map(user -> buildResponse(user, reunion))
                .collect(Collectors.toList());
    }

    public List<UserResponse> findUsersWithoutReunion() {
        return repository.findAll().stream()
                .filter(user -> user.getReunionId() == null || user.getReunionId().isBlank())
                .map(user -> buildResponse(user, null))
                .collect(Collectors.toList());
    }

    public UserResponse findByEmail(String email) {
        return repository.findByEmail(email)
                .map(mapper::fromUser)
                .orElse(null);
    }

    private ReunionResponse resolveReunion(String reunionId) {
        if (reunionId == null || reunionId.isBlank()) return null;
        try {
            return reunionclient.findReunionById(reunionId).orElse(null);
        } catch (Exception e) {
            log.debug("Service réunion inaccessible pour reunionId={} : {}", reunionId, e.getMessage());
            return null;
        }
    }

    private UserResponse buildResponse(User user, ReunionResponse reunion) {
        return new UserResponse(
                user.getId(),
                user.getNom(),
                user.getPrenom(),
                user.getEmail(),
                user.getMotDePasse(),
                user.getRole() != null ? user.getRole().toString() : null,
                user.getReunionId(),
                reunion
        );
    }
}
