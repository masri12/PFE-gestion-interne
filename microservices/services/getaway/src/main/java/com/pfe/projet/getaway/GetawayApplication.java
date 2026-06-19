package com.pfe.projet.getaway;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;

@SpringBootApplication
public class GetawayApplication {

    public static void main(String[] args) {
        new SpringApplicationBuilder(GetawayApplication.class)
                .properties(
                        "server.port=8222",
                        "spring.application.name=gateway-service",
                        "spring.main.web-application-type=reactive",
                        "spring.cloud.config.enabled=false",
                        "spring.cloud.gateway.discovery.locator.enabled=true",
                        "spring.cloud.gateway.discovery.locator.lower-case-service-id=true",
                        "spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:9098/realms/micro-services",
                        "eureka.client.service-url.defaultZone=http://localhost:8070/eureka/",
                        "app.security.enabled=true"
                )
                .run(args);
    }
}