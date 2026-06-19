package com.pfe.projet.Reunions;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AsyncNotificationService {

    private final UserService userService;
    private final KafkaProducerService kafkaProducerService;
    private final EmailService emailService;

    @Async
    public void sendCreationNotifications(Reunion savedReunion, List<Long> userIds, Date date) {
        if (userIds == null || userIds.isEmpty()) return;

        String formattedDate = date != null ? new SimpleDateFormat("yyyy-MM-dd").format(date) : "";
        List<String> emails = new ArrayList<>();

        for (Long userId : userIds) {
            try {
                UserResponse user = userService.getUserById(userId);
                ReunionNotificationDTO dto = new ReunionNotificationDTO();
                dto.setUserId(user.getId());
                dto.setUserNom(user.getNom());
                dto.setTitre(savedReunion.getTitre());
                dto.setLieu(savedReunion.getLieu());
                dto.setDate(formattedDate);
                dto.setHeure(savedReunion.getHeure());
                dto.setDescription(savedReunion.getDescription());
                dto.setType("CREATION");
                kafkaProducerService.sendReunionNotification(dto);
                if (user.getEmail() != null && !user.getEmail().isBlank()) {
                    emails.add(user.getEmail());
                }
            } catch (Exception e) {
                log.warn("Notification création ignorée pour userId={} : {}", userId, e.getMessage());
            }
        }
        emailService.notifyReunionCreated(savedReunion, emails);
    }

    @Async
    public void sendUpdateNotifications(Reunion reunion, ReunionRequest request) {
        if (request.userIds() == null) return;

        String formattedDate = request.date() != null
                ? new SimpleDateFormat("yyyy-MM-dd").format(request.date()) : "";
        List<String> emails = new ArrayList<>();

        for (Long userId : request.userIds()) {
            try {
                UserResponse user = userService.getUserById(userId);
                ReunionNotificationDTO dto = new ReunionNotificationDTO();
                dto.setUserId(user.getId());
                dto.setUserNom(user.getNom());
                dto.setTitre(request.titre());
                dto.setLieu(request.lieu());
                dto.setDate(formattedDate);
                dto.setHeure(request.heure());
                dto.setDescription(request.description());
                dto.setType("UPDATE");
                dto.setDescriptionAction(request.descriptionAction());
                dto.setDateAction(request.dateAction());
                kafkaProducerService.sendReunionNotification(dto);
                if (user.getEmail() != null && !user.getEmail().isBlank()) {
                    emails.add(user.getEmail());
                }
            } catch (Exception e) {
                log.warn("Notification update ignorée pour userId={} : {}", userId, e.getMessage());
            }
        }

        if (request.responsableActionId() != null) {
            try {
                UserResponse resp = userService.getUserById(request.responsableActionId());
                ReunionNotificationDTO dto = new ReunionNotificationDTO();
                dto.setUserId(resp.getId());
                dto.setUserNom(resp.getNom());
                dto.setTitre(request.titre());
                dto.setDate(formattedDate);
                dto.setType("ACTION");
                dto.setDescriptionAction(request.descriptionAction());
                dto.setDateAction(request.dateAction());
                kafkaProducerService.sendReunionNotification(dto);
            } catch (Exception e) {
                log.warn("Notification action ignorée : {}", e.getMessage());
            }
        }

        emailService.notifyReunionUpdated(reunion, emails);
    }

    @Async
    public void sendDeletionEmail(Reunion reunion, List<Long> userIds) {
        List<String> emails = new ArrayList<>();
        if (userIds != null) {
            for (Long userId : userIds) {
                try {
                    UserResponse user = userService.getUserById(userId);
                    if (user.getEmail() != null && !user.getEmail().isBlank()) {
                        emails.add(user.getEmail());
                    }
                } catch (Exception e) {
                    log.warn("Email suppression ignoré pour userId={} : {}", userId, e.getMessage());
                }
            }
        }
        emailService.notifyReunionDeleted(reunion, emails);
    }
}