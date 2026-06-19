package com.pfe.projet;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableFeignClients
@EnableAsync
public class InterventionsApplication {

    public static void main(String[] args) {
        new SpringApplicationBuilder(InterventionsApplication.class)
                .properties(
                        "server.port=8030",
                        "spring.application.name=interventions-service",
                        "spring.cloud.config.enabled=false",
                        "spring.datasource.url=jdbc:mysql://localhost:3306/pfe?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC&createDatabaseIfNotExist=true",
                        "spring.datasource.username=root",
                        "spring.datasource.password=",
                        "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
                        "spring.jpa.hibernate.ddl-auto=update",
                        "spring.jpa.open-in-view=false",
                        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect",
                        "spring.mail.host=localhost",
                        "spring.mail.port=1025",
                        "spring.servlet.multipart.max-file-size=20MB",
                        "spring.servlet.multipart.max-request-size=20MB",
                        "eureka.instance.prefer-ip-address=true",
                        "eureka.instance.hostname=localhost",
                        "eureka.client.service-url.defaultZone=http://localhost:8070/eureka/",
                        "app.notification.email.from=noreply@interventions.local",
                        "app.notification.email.recipients=mohamedali.masrii@gmail.com",
                        "app.notification.email.enabled=true"
                )
                .run(args);
    }

}