package com.pfe.projet.notifications;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

@Entity
@Getter
@Setter
@NoArgsConstructor
@ToString
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String message;

    private Date dateEnvoi;

    private Long userId;

    public Notification(Long userId, String message) {
        this.userId = userId;
        this.message = message;
        this.dateEnvoi = new Date();
    }

    public Notification(Long id, String message, Date dateEnvoi, Long userId) {
        this.id = id;
        this.message = message;
        this.dateEnvoi = dateEnvoi;
        this.userId = userId;
    }
}
