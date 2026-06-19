package com.pfe.projet;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableFeignClients(basePackages = "com.pfe.projet")
@EnableJpaAuditing
public class UsersApplication {

    public static void main(String[] args) {
        new SpringApplicationBuilder(UsersApplication.class)
                .properties(
                        "server.port=8090",
                        "spring.application.name=users-service",
                        "spring.cloud.config.enabled=false",
                        "spring.datasource.url=jdbc:mysql://localhost:3306/users?serverTimezone=UTC&createDatabaseIfNotExist=true",
                        "spring.datasource.username=root",
                        "spring.datasource.password=",
                        "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
                        "spring.jpa.hibernate.ddl-auto=update",
                        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect",
                        "spring.kafka.bootstrap-servers=localhost:9092",
                        "spring.mail.host=localhost",
                        "spring.mail.port=1025",
                        "spring.jackson.serialization.fail-on-empty-beans=false",
                        "eureka.instance.prefer-ip-address=true",
                        "eureka.instance.hostname=localhost",
                        "eureka.client.service-url.defaultZone=http://localhost:8070/eureka/",
                        "keycloak.admin.server-url=http://localhost:9098",
                        "keycloak.admin.realm=micro-services",
                        "keycloak.admin.client-id=admin-cli",
                        "keycloak.admin.username=admin",
                        "keycloak.admin.password=admin"
                )
                .run(args);
    }
}