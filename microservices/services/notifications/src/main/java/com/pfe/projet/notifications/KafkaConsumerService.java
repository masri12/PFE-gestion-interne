package com.pfe.projet.notifications;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

// CORRECTIONS :
// - @RequiredArgsConstructor : injection via constructeur (fini @Autowired en champ)
// - ObjectMapper injecté (plus de new ObjectMapper() à chaque appel)
// - @Slf4j : logger SLF4J (fini System.out.println / System.err.println)
// - Email hardcodé "responsable@example.com" → récupéré depuis le DTO
// - Suppression de la branche "else if" fragile qui parsait des messages texte bruts
@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumerService {

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;
    private final UserClient userClient;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "reunion-notification-topic", groupId = "notification-group")
    public void listenToReunionNotification(String message) {
        log.debug("Message Kafka reçu : {}", message);

        if (message == null || message.isBlank()) {
            log.warn("Message Kafka vide reçu, ignoré.");
            return;
        }

        try {
            if (!message.trim().startsWith("{")) {
                log.warn("Message Kafka non-JSON reçu, ignoré : {}", message);
                return;
            }

            ReunionNotificationDTO dto = objectMapper.readValue(message, ReunionNotificationDTO.class);

            if (dto.getUserId() == null) {
                log.warn("DTO sans userId, notification ignorée.");
                return;
            }

            String type = dto.getType();

            if ("CREATION".equalsIgnoreCase(type)) {
                handleCreation(dto);
            } else if ("UPDATE".equalsIgnoreCase(type)) {
                handleUpdate(dto);
            } else if ("ACTION".equalsIgnoreCase(type)) {
                handleAction(dto);
            } else {
                log.info("Type de notification inconnu '{}', ignoré.", type);
            }

        } catch (Exception e) {
            log.error("Erreur lors du traitement du message Kafka : {}", e.getMessage(), e);
        }
    }

    private void handleCreation(ReunionNotificationDTO dto) {
        String text = String.format(
                "Bonjour %s, une nouvelle réunion a été créée : \"%s\"\nLieu : %s | Date : %s | Heure : %s\n%s",
                dto.getUserNom(), dto.getTitre(), dto.getLieu(), dto.getDate(), dto.getHeure(), dto.getDescription()
        );
        saveNotification(dto.getUserId(), text);

        String email = getEmail(dto.getUserId());
        if (email != null) {
            String subject = "Nouvelle réunion : " + dto.getTitre();
            String body = String.format(
                    "Bonjour %s,\n\nUne réunion aura lieu le %s à %s dans %s.\n\nDétails : %s\n\nCordialement,\nL'équipe",
                    dto.getUserNom(), dto.getDate(), dto.getHeure(), dto.getLieu(), dto.getDescription()
            );
            emailService.sendEmail(email, subject, body);
        }
    }

    private void handleUpdate(ReunionNotificationDTO dto) {
        String text = String.format(
                "La réunion \"%s\" a été mise à jour.\nNouvelle date : %s | Heure : %s | Lieu : %s",
                dto.getTitre(), dto.getDate(), dto.getHeure(), dto.getLieu()
        );
        saveNotification(dto.getUserId(), text);
    }

    private void handleAction(ReunionNotificationDTO dto) {
        String text = String.format(
                "Vous êtes responsable d'une action dans la réunion \"%s\".\nDate de l'action : %s\nDétails : %s",
                dto.getTitre(),
                dto.getDateAction() != null ? dto.getDateAction().toString() : "Non définie",
                dto.getDescriptionAction() != null ? dto.getDescriptionAction() : ""
        );
        saveNotification(dto.getUserId(), text);

        // CORRECTION : email récupéré dynamiquement (plus d'email hardcodé)
        String email = getEmail(dto.getUserId());
        if (email != null) {
            emailService.sendEmail(email, "Action assignée dans : " + dto.getTitre(), text);
        }
    }

    private void saveNotification(Long userId, String text) {
        Notification notification = new Notification(userId, text);
        notificationRepository.save(notification);
        log.info("Notification enregistrée pour l'utilisateur ID : {}", userId);
    }

    private String getEmail(Long userId) {
        try {
            UserDTO user = userClient.getUserById(userId);
            return (user != null) ? user.getEmail() : null;
        } catch (Exception e) {
            log.warn("Impossible de récupérer l'email pour userId={} : {}", userId, e.getMessage());
            return null;
        }
    }
}
