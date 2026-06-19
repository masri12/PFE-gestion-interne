package com.example.discovery;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class DiscoveryApplication {

	public static void main(String[] args) {
		new SpringApplicationBuilder(DiscoveryApplication.class)
				.properties(
						"server.port=8070",
						"spring.application.name=discovery-service",
						"eureka.instance.hostname=localhost",
						"eureka.client.register-with-eureka=false",
						"eureka.client.fetch-registry=false",
						"eureka.client.service-url.defaultZone=http://localhost:8070/eureka/"
				)
				.run(args);
	}

}