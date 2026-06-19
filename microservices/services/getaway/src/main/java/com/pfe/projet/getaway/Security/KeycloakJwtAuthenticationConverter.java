package com.pfe.projet.getaway.Security;


import org.springframework.core.convert.converter.Converter;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.stream.Stream;
import java.util.HashSet;

import static java.util.stream.Collectors.toSet;

public class KeycloakJwtAuthenticationConverter implements Converter<Jwt, Mono<AbstractAuthenticationToken>> {
    private final JwtGrantedAuthoritiesConverter jwtGrantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();

    @Override
    public Mono<AbstractAuthenticationToken> convert(Jwt source) {
        return Mono.just(new JwtAuthenticationToken(
                source,
                Stream.concat(
                        jwtGrantedAuthoritiesConverter.convert(source).stream(),
                        extractResourceRoles(source).stream()
                ).collect(toSet())
        ));
    }

    private Collection<? extends GrantedAuthority> extractResourceRoles(Jwt jwt) {
        Set<GrantedAuthority> authorities = new HashSet<>();

        // Extract realm roles (MANAGER, RESSOURCES_HUMAINES, RESPONSABLE_TECHNIQUE, Membre_equipe)
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess != null) {
            List<String> realmRoles = (List<String>) realmAccess.getOrDefault("roles", Collections.emptyList());
            realmRoles.stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .forEach(authorities::add);
        }

        // Extract client roles from resource_access
        Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
        if (resourceAccess != null) {
            resourceAccess.forEach((clientId, clientRoles) -> {
                Map<String, Object> clientData = (Map<String, Object>) clientRoles;
                List<String> roles = (List<String>) clientData.getOrDefault("roles", Collections.emptyList());
                roles.stream()
                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role.replace("-", "_")))
                        .forEach(authorities::add);
            });
        }

        return authorities;
    }
}