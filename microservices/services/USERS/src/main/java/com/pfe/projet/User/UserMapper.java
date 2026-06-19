package com.pfe.projet.User;

import com.pfe.projet.reunion.ReunionResponse;
import com.pfe.projet.reunion.reunionclient;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

// CORRECTION : @Component est correct pour un mapper, pas @Service
@Component
public class UserMapper {

    private final reunionclient reunionclient;

    public UserMapper(reunionclient reunionclient) {
        this.reunionclient = reunionclient;
    }

    public User toUser(UserRequest request) {
        if (request == null) {
            return null;
        }
        return User.builder()
                .id(request.id())
                .nom(request.nom())
                .prenom(request.prenom())
                .email(request.email())
                .motDePasse(request.motDePasse())
                .role(request.role())
                .reunionId(request.reunionId())
                .notificationIds(new ArrayList<>())
                .build();
    }

    public UserResponse fromUser(User user) {
        if (user == null) {
            return null;
        }

        ReunionResponse reunion = null;
        String reunionId = user.getReunionId();

        if (reunionId != null && !reunionId.isBlank()) {
            try {
                reunion = reunionclient.findReunionById(reunionId).orElse(null);
            } catch (Exception e) {
                reunion = null;
            }
        }

        return new UserResponse(
                user.getId(),
                user.getNom(),
                user.getPrenom(),
                user.getEmail(),
                user.getMotDePasse(),
                user.getRole() != null ? user.getRole().toString() : null,
                user.getReunionId(),
                reunion
        );
    }
}
