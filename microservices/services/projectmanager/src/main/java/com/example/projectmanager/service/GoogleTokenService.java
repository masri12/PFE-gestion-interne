package com.example.projectmanager.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.Map;

@Service
public class GoogleTokenService {

    private final RestTemplate restTemplate;

    @Value("${google.oauth.client-id:}")
    private String clientId;

    @Value("${google.oauth.client-secret:}")
    private String clientSecret;

    @Value("${google.oauth.refresh-token:}")
    private String refreshToken;

    @Value("${google.drive.access-token:}")
    private String staticAccessToken;

    private String cachedAccessToken;
    private Instant tokenExpiry = Instant.EPOCH;

    public GoogleTokenService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public String getValidAccessToken() {
        // Si refresh token configuré → auto-refresh
        if (refreshToken != null && !refreshToken.isBlank()
                && clientId != null && !clientId.isBlank()
                && clientSecret != null && !clientSecret.isBlank()) {

            if (cachedAccessToken == null || Instant.now().isAfter(tokenExpiry.minusSeconds(60))) {
                refreshAccessToken();
            }
            return cachedAccessToken;
        }

        // Fallback : token statique dans application.properties
        if (staticAccessToken == null || staticAccessToken.isBlank()) {
            throw new IllegalStateException(
                "Token Google non configuré. Ajoutez google.oauth.refresh-token + client-id + client-secret dans application.properties"
            );
        }
        return staticAccessToken;
    }

    private void refreshAccessToken() {
        String url = "https://oauth2.googleapis.com/token";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_token");
        form.add("refresh_token", refreshToken);
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(form, headers);

        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                url, HttpMethod.POST, request,
                new ParameterizedTypeReference<>() {}
            );

            Map<String, Object> body = response.getBody();
            if (body == null || !body.containsKey("access_token")) {
                throw new IllegalStateException("Réponse invalide lors du refresh du token Google.");
            }

            cachedAccessToken = String.valueOf(body.get("access_token"));
            int expiresIn = body.containsKey("expires_in")
                ? ((Number) body.get("expires_in")).intValue()
                : 3600;
            tokenExpiry = Instant.now().plusSeconds(expiresIn);

        } catch (Exception e) {
            throw new IllegalStateException("Impossible de renouveler le token Google : " + e.getMessage());
        }
    }
}