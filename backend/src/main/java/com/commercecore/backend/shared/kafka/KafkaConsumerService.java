package com.commercecore.backend.shared.kafka;

import jakarta.annotation.PostConstruct;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class KafkaConsumerService {
    private static final Logger logger = LoggerFactory.getLogger(KafkaConsumerService.class);
    private static final String TOPIC_NAME = "orders.created";
    private static final String GROUP_ID = "commerce-core-group";

    @PostConstruct
    public void init() {
        logger.info("🚨 KAFKA CONSUMER BEAN CREATED SUCCESSFULLY! 🚨");
    }
    // This is the most robust, fail-proof way to listen in Spring Kafka
    @KafkaListener(topics = TOPIC_NAME, groupId = GROUP_ID)
    public void listenOrderCreatedEvent(ConsumerRecord<String, String> record) {
        logger.info("📥 Consumer: Picked up ticket from Kafka bin [{}] | Key: {} | Message: {}",
                record.topic(), record.key(), record.value());
    }
}