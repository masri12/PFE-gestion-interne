package com.pfe.projet.notifications;

import org.springframework.stereotype.Component;

// CORRECTION : @Component est correct pour un mapper, pas @Service
@Component
public class NotificationMapper {

    public Notification toNotification(NotificationRequest request) {
        if (request == null) {
            return null;
        }
        Notification notification = new Notification();
        notification.setId(request.id());
        notification.setMessage(request.message());
        notification.setDateEnvoi(request.dateEnvoi());
        return notification;
    }

    public NotificationResponse fromNotification(Notification notification) {
        if (notification == null) {
            return null;
        }
        return new NotificationResponse(
                notification.getId(),
                notification.getMessage(),
                notification.getDateEnvoi(),
                null,
                notification.getUserId()
        );
    }
}
