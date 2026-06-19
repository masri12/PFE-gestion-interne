package com.pfe.projet.getaway.Security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.reactive.CorsConfigurationSource;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private final CorsConfigurationSource corsConfigurationSource;

    // CORRECTION : propriété pour activer/désactiver la sécurité JWT
    // Mettre app.security.enabled=false dans application.yml pour développer sans Keycloak
    @Value("${app.security.enabled:true}")
    private boolean securityEnabled;

    public SecurityConfig(CorsConfigurationSource corsConfigurationSource) {
        this.corsConfigurationSource = corsConfigurationSource;
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource));

        if (securityEnabled) {
            http.authorizeExchange(exchange -> exchange
                    .pathMatchers(HttpMethod.OPTIONS).permitAll()
                    // Notifications + Routines → tous les rôles authentifiés
                    .pathMatchers("/api/v1/Notifications/**").authenticated()
                    .pathMatchers(HttpMethod.GET, "/api/v1/Routines/**").authenticated()
                    // PATCH statut : tout utilisateur authentifié (contrôle d'accès côté Angular)
                    .pathMatchers(HttpMethod.PATCH, "/api/v1/Routines/**").authenticated()
                    // POST/PUT/DELETE : MANAGER uniquement
                    .pathMatchers(HttpMethod.POST, "/api/v1/Routines/**").hasRole("MANAGER")
                    .pathMatchers(HttpMethod.PUT, "/api/v1/Routines/**").hasRole("MANAGER")
                    .pathMatchers(HttpMethod.DELETE, "/api/v1/Routines/**").hasRole("MANAGER")
                    // Réunions : lecture → MANAGER + RH + RT ; écriture → MANAGER + RH
                    .pathMatchers(HttpMethod.GET, "/api/v1/Reunions/**").hasAnyRole("MANAGER", "RESSOURCES_HUMAINES", "RESPONSABLE_TECHNIQUE")
                    .pathMatchers("/api/v1/Reunions/**").hasAnyRole("MANAGER", "RESSOURCES_HUMAINES")
                    // Interventions : lecture → MANAGER, RT, MEMBRE ; écriture → MANAGER, RT
                    .pathMatchers(HttpMethod.GET, "/api/v1/Interventions/**")
                        .hasAnyRole("MANAGER", "RESPONSABLE_TECHNIQUE", "Membre_equipe")
                    // PATCH statut uniquement → MANAGER, RT, MEMBRE
                    .pathMatchers(HttpMethod.PATCH, "/api/v1/Interventions/**")
                        .hasAnyRole("MANAGER", "RESPONSABLE_TECHNIQUE", "Membre_equipe")
                    .pathMatchers("/api/v1/Interventions/**")
                        .hasAnyRole("MANAGER", "RESPONSABLE_TECHNIQUE")
                    // Projets : lecture → MANAGER, RT, MEMBRE ; écriture → MANAGER, RT
                    .pathMatchers(HttpMethod.GET, "/api/v1/Projects/**")
                        .hasAnyRole("MANAGER", "RESPONSABLE_TECHNIQUE", "Membre_equipe")
                    .pathMatchers("/api/v1/Projects/**")
                        .hasAnyRole("MANAGER", "RESPONSABLE_TECHNIQUE")
                    // Tâches : MANAGER + RT + MEMBRE
                    .pathMatchers("/api/v1/Taches/**")
                        .hasAnyRole("MANAGER", "RESPONSABLE_TECHNIQUE", "Membre_equipe")
                    // Profil + liste courte → tout utilisateur authentifié (nécessaire pour identifier le user courant)
                    .pathMatchers(HttpMethod.GET, "/api/v1/Users/me").authenticated()
                    .pathMatchers(HttpMethod.GET, "/api/v1/Users/by-email").authenticated()
                    .pathMatchers(HttpMethod.GET, "/api/v1/Users/short-info").authenticated()
                    // Lecture complète utilisateurs → MANAGER + RH + RT
                    .pathMatchers(HttpMethod.GET, "/api/v1/Users/**").hasAnyRole("MANAGER", "RESSOURCES_HUMAINES", "RESPONSABLE_TECHNIQUE")
                    // Gestion utilisateurs (créer/modifier/supprimer) → MANAGER uniquement
                    .pathMatchers("/api/v1/Users/**").hasRole("MANAGER")
                    .anyExchange().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt ->
                jwt.jwtAuthenticationConverter(new KeycloakJwtAuthenticationConverter())
            ));
        } else {
            // Mode développement sans Keycloak
            http.authorizeExchange(exchange -> exchange.anyExchange().permitAll());
        }

        return http.build();
    }
}
