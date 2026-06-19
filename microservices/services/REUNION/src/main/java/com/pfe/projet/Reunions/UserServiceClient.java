package com.pfe.projet.Reunions;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "user-service", url = "${services.user.url:http://localhost:8090}")
public interface UserServiceClient {

    @GetMapping("/api/v1/Users/{user-id}")
    UserResponse getUserById(@PathVariable("user-id") Long userId);

    @GetMapping("/api/v1/Users/reunion/{reunionId}/participants")
    List<UserResponse> getParticipantsByReunionId(@PathVariable("reunionId") Long reunionId);
}