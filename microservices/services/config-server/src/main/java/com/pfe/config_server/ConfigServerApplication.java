package com.pfe.config_server;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cloud.config.server.EnableConfigServer;

@SpringBootApplication
@EnableConfigServer
public class ConfigServerApplication {

	public static void main(String[] args) {
		new SpringApplicationBuilder(ConfigServerApplication.class)
				.profiles("native")
				.properties(
						"server.port=8888",
						"spring.application.name=config-server",
						"spring.cloud.config.server.native.search-locations=classpath:/configurations"
				)
				.run(args);
	}

}
