package com.pfe.projet.notifications;

import com.pfe.projet.exception.NotificationNotFoundException;
import io.micrometer.common.util.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

import static java.lang.String.format;

// CORRECTIONS :
// - @RequiredArgsConstructor : injection via constructeur
// - sendNotificationToUser() centralisé ici (logique email + repo)
// - @Slf4j pour les logs
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository repository;
    private final NotificationMapper mapper;
    private final UserClient userClient;
    private final JavaMailSender mailSender;

    public Long createNotification(NotificationRequest request) {
        return repository.save(mapper.toNotification(request)).getId();
    }

    public void updateNotification(NotificationRequest request) {
        Notification notification = repository.findById(request.id())
                .orElseThrow(() -> new NotificationNotFoundException(
                        format("Cannot update: No notification found with ID :: %s", request.id())
                ));
        if (StringUtils.isNotBlank(request.message())) notification.setMessage(request.message());
        if (request.dateEnvoi() != null) notification.setDateEnvoi(request.dateEnvoi());
        repository.save(notification);
    }

    public List<NotificationResponse> findAllNotifications() {
        return repository.findAll().stream()
                .map(n -> new NotificationResponse(n.getId(), n.getMessage(), n.getDateEnvoi(), null, n.getUserId()))
                .collect(Collectors.toList());
    }

    public List<NotificationResponse> findByUserId(Long userId) {
        return repository.findByUserId(userId).stream()
                .map(n -> new NotificationResponse(n.getId(), n.getMessage(), n.getDateEnvoi(), null, n.getUserId()))
                .collect(Collectors.toList());
    }

    public boolean existsById(Long notificationId) {
        return repository.existsById(notificationId);
    }

    public NotificationResponse findById(Long notificationId) {
        Notification notification = repository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(
                        format("No notification found with ID:: %s", notificationId)
                ));
        return new NotificationResponse(
                notification.getId(), notification.getMessage(),
                notification.getDateEnvoi(), null, notification.getUserId()
        );
    }

    public void deleteNotification(Long notificationId) {
        repository.deleteById(notificationId);
    }

    // Centralisé ici depuis le controller
    public NotificationResponse sendNotificationToUser(Notification notification) {
        UserDTO user = userClient.getUserById(notification.getUserId());
        if (user == null) {
            return new NotificationResponse(null, "Utilisateur non trouvé", null, null, notification.getUserId());
        }
        Notification saved = repository.save(notification);
        sendEmailToUser(user, saved.getMessage());
        return new NotificationResponse(saved.getId(), saved.getMessage(), saved.getDateEnvoi(), user, saved.getUserId());
    }

    private void sendEmailToUser(UserDTO user, String message) {
        if (user == null || user.getEmail() == null) return;
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setTo(user.getEmail());
            mail.setSubject("Notification de réunion");
            mail.setText("Bonjour " + user.getPrenom() + ",\n\n" +
                    "Vous avez une nouvelle notification :\n" + message + "\n\n" +
                    "Cordialement,\nVotre équipe");
            mailSender.send(mail);
        } catch (Exception e) {
            log.warn("Erreur lors de l'envoi de l'email à {} : {}", user.getEmail(), e.getMessage());
        }
    }

    public UserDTO fetchUser(Long userId) {
        return userClient.getUserById(userId);
    }
}
