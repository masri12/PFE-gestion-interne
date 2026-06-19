package com.pfe.projet.notifications;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Optional;

@FeignClient(name = "notification-service", url = "http://localhost:8050")
public interface NotificationClient {

    @GetMapping("/api/v1/Notifications/{notificationId}")
    Optional<NotificationResponse> getNotificationById(@PathVariable Long notificationId);

    @GetMapping("/api/v1/Notifications/user/{userId}")
    List<NotificationResponse> getNotificationsByUserId(@PathVariable Long userId);
}
