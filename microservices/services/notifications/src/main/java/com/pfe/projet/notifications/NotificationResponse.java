package com.pfe.projet.notifications;

import java.util.Date;

public class NotificationResponse {

    private Long id;
    private String message;
    private Date dateEnvoi;
    private UserDTO user;
    private Long userId;

    public NotificationResponse(Long id, String message, Date dateEnvoi, UserDTO user, Long userId) {
        this.id = id;
        this.message = message;
        this.dateEnvoi = dateEnvoi;
        this.user = user;
        this.userId = userId;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Date getDateEnvoi() { return dateEnvoi; }
    public void setDateEnvoi(Date dateEnvoi) { this.dateEnvoi = dateEnvoi; }

    public UserDTO getUser() { return user; }
    public void setUser(UserDTO user) { this.user = user; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    @Override
    public String toString() {
        return "NotificationResponse{id=" + id + ", message='" + message + "', dateEnvoi=" + dateEnvoi
                + ", userId=" + userId + '}';
    }
}
