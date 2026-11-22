package com.commercecore.backend.shared.outbox;

import com.commercecore.backend.shared.kafka.KafkaProducerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OutboxPollerService {
    private static final Logger LOG = LoggerFactory.getLogger(OutboxPollerService.class);

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaProducerService kafkaProducerService;

    public OutboxPollerService(OutboxEventRepository outboxEventRepository,
                               KafkaProducerService kafkaProducerService) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaProducerService = kafkaProducerService;
    }

    // 1. @Scheduled triggers this method every 5 seconds (or whatever is in application.yml)
    @Scheduled(fixedDelayString = "${outbox.poller.delay-ms:5000}")

    // 2. @Transactional is CRITICAL. It keeps the database connection open so the
    // FOR UPDATE SKIP LOCKED rows remain locked until this method finishes.
    @Transactional
    public void pollAndPublish() {

        // 3. Fetch a batch of unpublished events
        List<OutboxEvent> events = outboxEventRepository.findUnpublishedBatch(50);

        if (events.isEmpty()) {
            return;
        }

        LOG.info("Poller found {} unpublished events to process", events.size());

        // 4. Iterate through the fetched events
        for (OutboxEvent event : events) {
            try {
                // 5. Publish to Kafka.
                // Note: You may need to update your KafkaProducerService to accept
                // a dynamic topic (event.getEventType()) instead of a hardcoded one.
                kafkaProducerService.sendOrderCreatedEvent(event.getEventType(), event.getPayload());

                // 6. Mark the event as published.
                // Because of @Transactional, Hibernate's "dirty checking" will
                // automatically save this state change to the DB when the method completes.
                event.markPublished();

            } catch (Exception e) {
                // 7. If publishing fails, we log and throw.
                // This triggers the @Transactional rollback, resetting the 'published'
                // flag for ALL events in this batch so they can be retried.
                LOG.error("Failed to publish outbox event {}. Rolling back batch.", event.getId(), e);
                throw new RuntimeException("Outbox publish failed", e);
            }
        }
    }
}