package com.pfe.client;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;

@SpringBootApplication
public class ClientApplication {

	public static void main(String[] args) {
		new SpringApplicationBuilder(ClientApplication.class)
				.properties(
						"server.port=8020",
						"spring.application.name=client-service",
						"spring.cloud.config.enabled=false",
						"spring.datasource.url=jdbc:mysql://localhost:3307/clients?serverTimezone=UTC&createDatabaseIfNotExist=true",
						"spring.datasource.username=root",
						"spring.datasource.password=root_password",
						"spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
						"spring.jpa.hibernate.ddl-auto=update",
						"spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect",
						"eureka.instance.prefer-ip-address=true",
						"eureka.instance.hostname=localhost",
						"eureka.client.service-url.defaultZone=http://localhost:8070/eureka/"
				)
				.run(args);
	}

}