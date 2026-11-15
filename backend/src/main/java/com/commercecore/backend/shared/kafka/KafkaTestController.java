package com.commercecore.backend.shared.kafka;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class KafkaTestController {

    private final KafkaProducerService producerService;

    public KafkaTestController(KafkaProducerService producerService) {
        this.producerService = producerService;
    }

    @PostMapping("/api/v1/test/kafka")
    public ResponseEntity<String> triggerKafkaEvent(
            @RequestParam(defaultValue = "ORDER-999") String orderId,
            @RequestParam(defaultValue = "Test message from API") String message) {

        producerService.sendOrderCreatedEvent(orderId, message);
        return ResponseEntity.ok("Message sent to Kafka! Check your console logs for the Consumer output.");
    }
}