package com.pfe.projet;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class NotificationsApplication {

	public static void main(String[] args) {
		new SpringApplicationBuilder(NotificationsApplication.class)
				.properties(
						"server.port=8050",
						"spring.application.name=notification-service",
						"spring.cloud.config.enabled=false",
						"spring.datasource.url=jdbc:mysql://localhost:3306/pfe?serverTimezone=UTC&createDatabaseIfNotExist=true",
						"spring.datasource.username=root",
						"spring.datasource.password=",
						"spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
						"spring.jpa.hibernate.ddl-auto=update",
						"spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect",
						"spring.kafka.bootstrap-servers=localhost:9092",
						"spring.kafka.consumer.group-id=notification-group",
						"spring.kafka.consumer.auto-offset-reset=earliest",
						"spring.mail.host=localhost",
						"spring.mail.port=1025",
						"eureka.instance.prefer-ip-address=true",
						"eureka.instance.hostname=localhost",
						"eureka.client.service-url.defaultZone=http://localhost:8070/eureka/"
				)
				.run(args);
	}

}