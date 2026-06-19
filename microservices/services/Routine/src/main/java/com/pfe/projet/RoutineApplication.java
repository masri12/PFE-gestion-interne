package com.pfe.projet;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableFeignClients
@EnableJpaAuditing
@EnableAsync
public class RoutineApplication {

	public static void main(String[] args) {
		new SpringApplicationBuilder(RoutineApplication.class)
				.properties(
						"server.port=8060",
						"spring.application.name=routine-service",
						"spring.cloud.config.enabled=false",
						"spring.datasource.url=jdbc:mysql://localhost:3306/pfe?serverTimezone=UTC&createDatabaseIfNotExist=true",
						"spring.datasource.username=root",
						"spring.datasource.password=",
						"spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
						"spring.jpa.hibernate.ddl-auto=update",
						"spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect",
						"spring.mail.host=localhost",
						"spring.mail.port=1025",
						"eureka.instance.prefer-ip-address=true",
						"eureka.instance.hostname=localhost",
						"eureka.client.service-url.defaultZone=http://localhost:8070/eureka/",
						"app.notification.email.from=noreply@routine.local",
						"app.notification.email.recipients=mohamedali.masrii@gmail.com",
						"app.notification.email.enabled=true"
				)
				.run(args);
	}

}