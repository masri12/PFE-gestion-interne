package com.pfe.projet.reunion;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Optional;

@FeignClient(name = "reunions-service", url = "http://localhost:8010")
public interface reunionclient {

    @GetMapping("/api/v1/Reunions/{reunion-id}")
    Optional<ReunionResponse> findReunionById(@PathVariable("reunion-id") String reunionId);
}
