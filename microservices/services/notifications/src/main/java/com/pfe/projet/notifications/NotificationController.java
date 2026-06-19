package com.pfe.projet.notifications;

import feign.FeignException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

// CORRECTIONS :
// - @RequiredArgsConstructor : injection uniquement via constructeur
// - NotificationRepository supprimé du controller (délégué à NotificationService)
// - JavaMailSender supprimé du controller (délégué à EmailService via NotificationService)
// - System.err.println → @Slf4j + log.error()
// - e.printStackTrace() → log.error()
@RestController
@RequestMapping("api/v1/Notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final NotificationService service;
    private final CsvExportService csvExportService;

    @GetMapping("/export-notifications/csv")
    public ResponseEntity<byte[]> exportNotificationsToCsv() throws IOException {
        byte[] csvData = csvExportService.exportNotificationsToCsv();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=notifications.csv")
                .header(HttpHeaders.CONTENT_TYPE, "text/csv")
                .body(csvData);
    }

    @PostMapping
    public ResponseEntity<Long> createNotification(@RequestBody @Valid NotificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createNotification(request));
    }

    @PutMapping
    public ResponseEntity<Void> updateNotification(@RequestBody @Valid NotificationRequest request) {
        service.updateNotification(request);
        return ResponseEntity.accepted().build();
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> findAll() {
        List<NotificationResponse> notifications = service.findAllNotifications();
        if (notifications.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(notifications);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<NotificationResponse>> findByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(service.findByUserId(userId));
    }

    @GetMapping("/exist/{notification-id}")
    public ResponseEntity<Boolean> existsById(@PathVariable("notification-id") Long notificationId) {
        return ResponseEntity.ok(service.existsById(notificationId));
    }

    @GetMapping("/{notification-id}")
    public ResponseEntity<NotificationResponse> findById(@PathVariable("notification-id") Long notificationId) {
        return ResponseEntity.ok(service.findById(notificationId));
    }

    @DeleteMapping("/{notification-id}")
    public ResponseEntity<Void> delete(@PathVariable("notification-id") Long notificationId) {
        service.deleteNotification(notificationId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/send")
    public ResponseEntity<NotificationResponse> sendNotification(@RequestBody Notification notification) {
        if (notification.getUserId() == null) {
            return ResponseEntity.badRequest().body(
                    new NotificationResponse(null, "Le userId est obligatoire", null, null, null)
            );
        }
        try {
            NotificationResponse response = service.sendNotificationToUser(notification);
            return ResponseEntity.ok(response);
        } catch (FeignException.NotFound e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    new NotificationResponse(null, "Utilisateur non trouvé", null, null, notification.getUserId())
            );
        } catch (Exception e) {
            log.error("Erreur lors de l'envoi de la notification : {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                    new NotificationResponse(null, "Erreur interne du serveur", null, null, null)
            );
        }
    }
}
