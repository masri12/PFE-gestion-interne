package com.pfe.projet.Reunions;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

// CORRECTIONS :
// - Nom de classe en PascalCase (à renommer le fichier en KafkaReunionTopicConfig.java manuellement dans l'IDE)
// - Nom de méthode en camelCase : ReunionTopic() → reunionTopic()
@Configuration
public class kafkaReunionTopicConfig {

    @Bean
    public NewTopic reunionTopic() {
        return TopicBuilder
                .name("reunion-notification-topic")
                .partitions(1)
                .replicas(1)
                .build();
    }
}