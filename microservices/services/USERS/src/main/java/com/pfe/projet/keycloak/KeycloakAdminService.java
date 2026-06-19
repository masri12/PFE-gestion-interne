package com.pfe.projet.keycloak;

import com.pfe.projet.User.UserRequest;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class KeycloakAdminService {

    private final Keycloak keycloak;
    private final String realm;

    public KeycloakAdminService(
            @Value("${keycloak.admin.server-url}") String serverUrl,
            @Value("${keycloak.admin.realm}") String realm,
            @Value("${keycloak.admin.client-id}") String clientId,
            @Value("${keycloak.admin.username}") String username,
            @Value("${keycloak.admin.password}") String password
    ) {
        this.realm = realm;
        this.keycloak = KeycloakBuilder.builder()
                .serverUrl(serverUrl)
                .realm("master")
                .clientId(clientId)
                .username(username)
                .password(password)
                .build();
    }

    // ── Créer un user dans Keycloak et lui assigner son rôle ─────────────────
    public String createUser(UserRequest request) {
        UsersResource usersResource = keycloak.realm(realm).users();

        UserRepresentation user = new UserRepresentation();
        user.setUsername(request.email());
        user.setEmail(request.email());
        user.setFirstName(request.prenom());
        user.setLastName(request.nom());
        user.setEnabled(true);
        user.setEmailVerified(true);

        if (request.motDePasse() != null && !request.motDePasse().isBlank()) {
            CredentialRepresentation cred = new CredentialRepresentation();
            cred.setType(CredentialRepresentation.PASSWORD);
            cred.setValue(request.motDePasse());
            cred.setTemporary(false);
            user.setCredentials(Collections.singletonList(cred));
        }

        try (Response response = usersResource.create(user)) {
            if (response.getStatus() == 201) {
                String location = response.getLocation().getPath();
                String keycloakId = location.substring(location.lastIndexOf('/') + 1);
                log.info("User created in Keycloak: {}", keycloakId);
                if (request.role() != null) {
                    assignRole(keycloakId, request.role().name());
                }
                return keycloakId;
            } else {
                log.error("Failed to create user in Keycloak: HTTP {}", response.getStatus());
                return null;
            }
        } catch (Exception e) {
            log.error("Error creating user in Keycloak: {}", e.getMessage());
            return null;
        }
    }

    // ── Mettre à jour un user Keycloak (email + prénom + nom + rôle) ──────────
    public void updateUser(String keycloakId, UserRequest request) {
        try {
            UserRepresentation user = keycloak.realm(realm).users().get(keycloakId).toRepresentation();
            if (request.nom() != null)    user.setLastName(request.nom());
            if (request.prenom() != null) user.setFirstName(request.prenom());
            if (request.email() != null)  { user.setEmail(request.email()); user.setUsername(request.email()); }

            keycloak.realm(realm).users().get(keycloakId).update(user);

            if (request.motDePasse() != null && !request.motDePasse().isBlank()) {
                CredentialRepresentation cred = new CredentialRepresentation();
                cred.setType(CredentialRepresentation.PASSWORD);
                cred.setValue(request.motDePasse());
                cred.setTemporary(false);
                keycloak.realm(realm).users().get(keycloakId).resetPassword(cred);
            }

            if (request.role() != null) {
                removeAllRoles(keycloakId);
                assignRole(keycloakId, request.role().name());
            }
            log.info("User updated in Keycloak: {}", keycloakId);
        } catch (Exception e) {
            log.error("Error updating user in Keycloak {}: {}", keycloakId, e.getMessage());
        }
    }

    // ── Supprimer un user de Keycloak ─────────────────────────────────────────
    public void deleteUser(String keycloakId) {
        try {
            keycloak.realm(realm).users().delete(keycloakId);
            log.info("User deleted from Keycloak: {}", keycloakId);
        } catch (Exception e) {
            log.error("Error deleting user from Keycloak {}: {}", keycloakId, e.getMessage());
        }
    }

    // ── Récupérer tous les users depuis Keycloak ──────────────────────────────
    public List<KeycloakUserDto> findAllUsers() {
        try {
            return keycloak.realm(realm).users().list(0, 200)
                    .stream()
                    .filter(u -> u.getUsername() != null
                            && !u.getUsername().equals("admin")
                            && !u.getUsername().startsWith("service-account-"))
                    .map(this::toDto)
                    .filter(dto -> dto.role() != null)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Error fetching users from Keycloak: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    // ── Trouver un user Keycloak par email ────────────────────────────────────
    public String findKeycloakIdByEmail(String email) {
        try {
            List<UserRepresentation> users = keycloak.realm(realm).users().searchByEmail(email, true);
            return users.isEmpty() ? null : users.get(0).getId();
        } catch (Exception e) {
            log.error("Error finding Keycloak user by email {}: {}", email, e.getMessage());
            return null;
        }
    }

    // ── Assignation de rôle ───────────────────────────────────────────────────
    private void assignRole(String keycloakId, String roleName) {
        try {
            RoleRepresentation role = keycloak.realm(realm).roles().get(roleName).toRepresentation();
            keycloak.realm(realm).users().get(keycloakId)
                    .roles().realmLevel().add(Collections.singletonList(role));
            log.info("Role '{}' assigned to user {}", roleName, keycloakId);
        } catch (Exception e) {
            log.error("Error assigning role '{}' to user {}: {}", roleName, keycloakId, e.getMessage());
        }
    }

    private void removeAllRoles(String keycloakId) {
        try {
            List<String> appRoles = List.of("MANAGER", "RESSOURCES_HUMAINES", "RESPONSABLE_TECHNIQUE", "Membre_equipe");
            List<RoleRepresentation> toRemove = keycloak.realm(realm).users().get(keycloakId)
                    .roles().realmLevel().listAll()
                    .stream()
                    .filter(r -> appRoles.contains(r.getName()))
                    .collect(Collectors.toList());
            if (!toRemove.isEmpty()) {
                keycloak.realm(realm).users().get(keycloakId).roles().realmLevel().remove(toRemove);
            }
        } catch (Exception e) {
            log.error("Error removing roles from user {}: {}", keycloakId, e.getMessage());
        }
    }

    private KeycloakUserDto toDto(UserRepresentation u) {
        String role = null;
        try {
            List<String> appRoles = List.of("MANAGER", "RESSOURCES_HUMAINES", "RESPONSABLE_TECHNIQUE", "Membre_equipe");
            role = keycloak.realm(realm).users().get(u.getId())
                    .roles().realmLevel().listAll()
                    .stream()
                    .map(RoleRepresentation::getName)
                    .filter(appRoles::contains)
                    .findFirst()
                    .orElse(null);
        } catch (Exception ignored) {}

        return new KeycloakUserDto(
                u.getId(),
                u.getLastName(),
                u.getFirstName(),
                u.getEmail(),
                role
        );
    }
}
