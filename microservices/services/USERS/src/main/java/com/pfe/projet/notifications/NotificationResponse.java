package com.pfe.projet.notifications;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Date;

/**
 * DTO for Notification responses from the Notification service.
 * Fields match the API contract of the Notification microservice.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class NotificationResponse {

    private Long id;
    private String message;
    private Date dateEnvoi;
    private Long userId;

    public NotificationResponse() {}

    public NotificationResponse(Long id, String message, Date dateEnvoi, Long userId) {
        this.id = id;
        this.message = message;
        this.dateEnvoi = dateEnvoi;
        this.userId = userId;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Date getDateEnvoi() { return dateEnvoi; }
    public void setDateEnvoi(Date dateEnvoi) { this.dateEnvoi = dateEnvoi; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
}
