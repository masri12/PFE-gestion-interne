package com.pfe.projet;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableFeignClients
@EnableDiscoveryClient
@EnableAsync
public class ReunionApplication {

    public static void main(String[] args) {
        new SpringApplicationBuilder(ReunionApplication.class)
                .properties(
                        "server.port=8010",
                        "spring.application.name=reunions-service",
                        "spring.cloud.config.enabled=false",
                        "spring.datasource.url=jdbc:mysql://localhost:3306/pfe?serverTimezone=UTC&createDatabaseIfNotExist=true",
                        "spring.datasource.username=root",
                        "spring.datasource.password=",
                        "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
                        "spring.jpa.hibernate.ddl-auto=update",
                        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect",
                        "spring.kafka.bootstrap-servers=localhost:9092",
                        "spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer",
                        "spring.kafka.producer.value-serializer=org.apache.kafka.common.serialization.StringSerializer",
                        "spring.kafka.admin.fail-fast=false",
                        "spring.mail.host=localhost",
                        "spring.mail.port=1025",
                        "spring.servlet.multipart.max-file-size=20MB",
                        "spring.servlet.multipart.max-request-size=20MB",
                        "spring.flyway.enabled=false",
                        "eureka.instance.prefer-ip-address=true",
                        "eureka.instance.hostname=localhost",
                        "eureka.client.service-url.defaultZone=http://localhost:8070/eureka/",
                        "app.notification.email.from=noreply@reunion.local",
                        "app.notification.email.recipients=mohamedali.masrii@gmail.com",
                        "app.notification.email.enabled=true"
                )
                .run(args);
    }
}