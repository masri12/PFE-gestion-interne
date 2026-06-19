package com.pfe.projet.User;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pfe.projet.exception.UserNotFoundException;
import com.pfe.projet.keycloak.KeycloakUserDto;
import com.pfe.projet.notifications.NotificationResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Base64;

import java.io.IOException;
import java.util.List;

// CORRECTIONS :
// - @RequiredArgsConstructor : injection uniquement via constructeur (fini @Autowired sur champ)
// - CsvExportService injecté via constructeur
@RestController
@RequestMapping("api/v1/Users")
@RequiredArgsConstructor
public class UserController {
    private final UserService service;
    private final CsvExportService csvExportService;

    @GetMapping("/export/csv")
    public ResponseEntity<byte[]> exportUsersToCsv() throws IOException {
        byte[] csvContent = csvExportService.exportUsersToCsv();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=users.csv")
                .header(HttpHeaders.CONTENT_TYPE, "text/csv")
                .body(csvContent);
    }

    @GetMapping("/{userId}/notifications")
    public ResponseEntity<List<NotificationResponse>> getUserNotifications(@PathVariable Long userId) {
        try {
            return ResponseEntity.ok(service.findNotificationsByUserId(userId));
        } catch (UserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        } catch (Exception e) {
            return ResponseEntity.ok(List.of());
        }
    }

    @GetMapping("/short-info")
    public ResponseEntity<List<UserShortInfo>> getAllUsersShortInfo() {
        return ResponseEntity.ok(service.findAllUsersShortInfo());
    }

    // Retourne les utilisateurs depuis Keycloak (avec rôles)
    @GetMapping("/keycloak")
    public ResponseEntity<List<KeycloakUserDto>> findAllFromKeycloak() {
        return ResponseEntity.ok(service.findAllUsersFromKeycloak());
    }

    @PostMapping
    public ResponseEntity<Long> createUser(@RequestBody @Valid UserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createUser(request));
    }

    @PutMapping
    public ResponseEntity<Void> updateUser(@RequestBody @Valid UserRequest request) {
        service.updateUser(request);
        return ResponseEntity.accepted().build();
    }

    @GetMapping
    public ResponseEntity<List<UserResponse>> findAll() {
        return ResponseEntity.ok(service.findAllUsers());
    }

    @GetMapping("/exist/{user-id}")
    public ResponseEntity<Boolean> existsById(@PathVariable("user-id") Long userId) {
        return ResponseEntity.ok(service.existsById(userId));
    }

    @GetMapping("/{user-id}")
    public ResponseEntity<UserResponse> findById(@PathVariable("user-id") Long userId) {
        try {
            return ResponseEntity.ok(service.findById(userId));
        } catch (UserNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @DeleteMapping("/{user-id}")
    public ResponseEntity<Void> delete(@PathVariable("user-id") Long userId) {
        service.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/reunion/{reunionId}/participants")
    public ResponseEntity<List<UserResponse>> getParticipantsByReunionId(@PathVariable String reunionId) {
        List<UserResponse> participants = service.findParticipantsByReunionId(reunionId);
        if (participants.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(participants);
    }

    @GetMapping("/by-email")
    public ResponseEntity<UserResponse> findByEmail(@RequestParam String email) {
        UserResponse user = service.findByEmail(email);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        return ResponseEntity.ok(user);
    }

    @GetMapping("/without-reunion")
    public ResponseEntity<List<UserResponse>> findAllWithoutReunion() {
        return ResponseEntity.ok(service.findUsersWithoutReunion());
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            String token = authHeader.substring(7);
            String[] parts = token.split("\\.");
            if (parts.length < 2) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            JsonNode claims = new ObjectMapper().readTree(payloadBytes);

            String email    = claims.has("email")              ? claims.get("email").asText(null)              : null;
            String username = claims.has("preferred_username") ? claims.get("preferred_username").asText(null) : null;

            UserResponse user = null;
            if (email != null && !email.isBlank()) {
                user = service.findByEmail(email);
            }
            if (user == null && username != null && !username.isBlank()) {
                user = service.findByEmail(username);
            }

            if (user == null) return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            return ResponseEntity.ok(user);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
