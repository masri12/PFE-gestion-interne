package com.pfe.projet.Reunions;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducerService {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    private static final String TOPIC = "reunion-notification-topic";

    public void sendReunionConfirmation(ReunionConfirmation reunionConfirmation) {
        sendToKafka(reunionConfirmation);
    }

    public void sendReunionNotification(ReunionNotificationDTO dto) {
        sendToKafka(dto);
    }

    private void sendToKafka(Object payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            Message<String> message = MessageBuilder
                    .withPayload(json)
                    .setHeader(KafkaHeaders.TOPIC, TOPIC)
                    .build();
            kafkaTemplate.send(message);
            log.debug("Message Kafka envoyé vers [{}]", TOPIC);
        } catch (Exception e) {
            // Kafka facultatif — l'email prend le relais
            log.warn("Kafka indisponible, notification Kafka ignorée : {}", e.getMessage());
        }
    }
}