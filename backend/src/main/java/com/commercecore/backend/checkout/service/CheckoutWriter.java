package com.commercecore.backend.checkout.service;

import com.commercecore.backend.order.domain.Order;
import com.commercecore.backend.order.domain.OrderItem;
import com.commercecore.backend.order.repo.OrderRepository;
import com.commercecore.backend.inventory.repo.InventoryRepository;
import com.commercecore.backend.shared.exception.InsufficientStockException;
import com.commercecore.backend.shared.outbox.OutboxEvent;
import com.commercecore.backend.shared.outbox.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
public class CheckoutWriter {

    private final OrderRepository orderRepository;
    private final InventoryRepository inventoryRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;


    private static final Duration RESERVATION_TTL = Duration.ofMinutes(15);

    public CheckoutWriter(OrderRepository orderRepository, InventoryRepository inventoryRepository,
                          OutboxEventRepository outboxEventRepository, ObjectMapper objectMapper) {
        this.orderRepository = orderRepository;
        this.inventoryRepository = inventoryRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
    }

    // THIS is the only place a DB connection is held, and only for a few milliseconds
    @Transactional(rollbackFor = Exception.class)
    public Order executeWrite(Order order, java.util.List<OrderItem> orderItems) {
        // 1. Save the order
        orderRepository.saveAndFlush(order);

        // 2. Create and Save outbox event
        try {
            OrderCreatedPayload payload = new OrderCreatedPayload(
                    order.getOrderId(),
                    order.getUserId(),
                    order.getTotal(),
                    order.getCurrency(),
                    orderItems.stream().map(item -> new OrderItemPayload(
                            item.getProductId(),
                            item.getQty(),
                            item.getUnitPrice()
                    )).toList()
            );

            // Serialize to JSON String
            String jsonPayload =  objectMapper.writeValueAsString(payload);

            // Create the outbox event
            OutboxEvent outboxEvent = new OutboxEvent(
                    "Order",
                    order.getOrderId(),
                    "ORDER_CREATED",
                    jsonPayload
            );
            outboxEventRepository.saveAndFlush(outboxEvent);
        }catch(JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize outbox payload for order: "+order.getOrderId(),e);
        }

        for (OrderItem item : orderItems) {
            int rowReserved = inventoryRepository.reserveInventory(item.getProductId(), item.getQty());
            if (rowReserved == 0) {
                throw new InsufficientStockException("DB Insufficient stock"); // Triggers rollback
            }
            inventoryRepository.insertReservation(order.getOrderId(),
                    item.getProductId(), item.getQty(),
                    Instant.now().plus(RESERVATION_TTL));
        }

        return order;
    }



    // --- Lightweight Records for safe JSON Serialization ---
    public record OrderCreatedPayload(UUID orderId, UUID userId, BigDecimal total, String currency, List<OrderItemPayload> items) {}
    public record OrderItemPayload(UUID productId, int quantity, BigDecimal unitPrice) {}
}