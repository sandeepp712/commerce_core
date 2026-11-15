package com.commercecore.backend.shared.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaProducerService {
    private static final Logger logger = LoggerFactory.getLogger(KafkaProducerService.class);
    private static final String TOPIC_NAME = "orders.created";

    private final KafkaTemplate<String, String> kafkaTemplate;

    public KafkaProducerService(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    // This is the waiter dropping the ticket in the bin
    public void sendOrderCreatedEvent(String orderId, String message) {
        logger.info("Producer: Dropping ticket into Kafka bin [{}] -> {}", TOPIC_NAME, message);
        kafkaTemplate.send(TOPIC_NAME, orderId, message );
    }
}