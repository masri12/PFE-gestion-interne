package com.pfe.projet.Reunions;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

// CORRECTION : Utilise le client Feign (UserServiceClient) au lieu de RestTemplate,
// ce qui est cohérent avec @EnableFeignClients déjà activé.
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserServiceClient userServiceClient;

    public UserResponse getUserById(Long userId) {
        return userServiceClient.getUserById(userId);
    }

    public List<UserResponse> getUsersByIds(List<Long> userIds) {
        return userIds.stream()
                .map(userServiceClient::getUserById)
                .collect(Collectors.toList());
    }

    public List<UserResponse> findByReunionId(Long reunionId) {
        return userServiceClient.getParticipantsByReunionId(reunionId);
    }

    public String getUserEmail(Long userId) {
        UserResponse user = getUserById(userId);
        return user != null ? user.getEmail() : null;
    }
}