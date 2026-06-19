package com.pfe.projet.Intervention;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserInterventionService {

    private final UserInterventionRepository userInterventionRepository;
    private final UserClient userClient;

    @Transactional
    public void addUserToIntervention(Long userId, Long interventionId) {
        UserIntervention userIntervention = new UserIntervention(userId, interventionId);
        userInterventionRepository.save(userIntervention);
    }

    @Transactional
    public void removeUsersFromIntervention(Long interventionId) {
        List<UserIntervention> userInterventions = userInterventionRepository.findByInterventionId(interventionId);
        userInterventionRepository.deleteAll(userInterventions);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getUsersForIntervention(Long interventionId) {
        List<UserIntervention> userInterventions = userInterventionRepository.findByInterventionId(interventionId);

        return userInterventions.stream()
                .map(userIntervention -> {
                    try {
                        UserDTO userDTO = userClient.getUserById(userIntervention.getUserId());
                        return UserResponse.builder()
                                .id(userDTO.getId())
                                .nom(userDTO.getNom())
                                .prenom(userDTO.getPrenom())
                                .email(userDTO.getEmail())
                                .role(userDTO.getRole())
                                .build();
                    } catch (Exception e) {
                        return null;
                    }
                })
                .filter(u -> u != null)
                .collect(Collectors.toList());
    }

}