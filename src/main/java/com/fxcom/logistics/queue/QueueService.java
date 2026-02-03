package com.fxcom.logistics.queue;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Service for sending messages to RabbitMQ queue
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class QueueService {
    
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    
    @Value("${app.queue.enabled:true}")
    private boolean queueEnabled;
    
    @Value("${app.queue.exchange:create-order}")
    private String exchange;
    
    @Value("${app.queue.routing-key.order.created:green}")
    private String orderCreatedRoutingKey;
    
    @Value("${app.queue.routing-key.order.updated:green}")
    private String orderUpdatedRoutingKey;
    
    /**
     * Send order created event to queue
     */
    public void sendOrderCreatedEvent(UUID organizationId, UUID storeId, UUID orderId, 
                                     String externalOrderId, Map<String, Object> orderData) {
        if (!queueEnabled) {
            log.warn("Queue is disabled, skipping message send for orderId={}", orderId);
            return;
        }
        
        log.info("Attempting to send order created event to queue: orderId={}, externalOrderId={}, exchange={}, routingKey={}", 
            orderId, externalOrderId, exchange, orderCreatedRoutingKey);
        
        try {
            QueueMessage message = QueueMessage.builder()
                .eventType("ORDER_CREATED")
                .timestamp(LocalDateTime.now())
                .organizationId(organizationId)
                .storeId(storeId)
                .entityId(orderId)
                .externalId(externalOrderId)
                .payload(orderData)
                .version("1.0")
                .build();
            
            log.debug("Message prepared: eventType={}, entityId={}, externalId={}", 
                message.getEventType(), message.getEntityId(), message.getExternalId());
            
            sendMessage(message, orderCreatedRoutingKey);
            log.info("✅ Order created event sent successfully to queue: orderId={}, externalOrderId={}, exchange={}, routingKey={}", 
                orderId, externalOrderId, exchange, orderCreatedRoutingKey);
        } catch (Exception e) {
            log.error("❌ Failed to send order created event to queue: orderId={}, exchange={}, routingKey={}", 
                orderId, exchange, orderCreatedRoutingKey, e);
            log.error("Error details: {}", e.getMessage(), e);
            // Don't throw exception - queue failure shouldn't break the main flow
        }
    }
    
    /**
     * Send order updated event to queue
     */
    public void sendOrderUpdatedEvent(UUID organizationId, UUID storeId, UUID orderId, 
                                     String externalOrderId, Map<String, Object> orderData) {
        if (!queueEnabled) {
            log.debug("Queue is disabled, skipping message send");
            return;
        }
        
        try {
            QueueMessage message = QueueMessage.builder()
                .eventType("ORDER_UPDATED")
                .timestamp(LocalDateTime.now())
                .organizationId(organizationId)
                .storeId(storeId)
                .entityId(orderId)
                .externalId(externalOrderId)
                .payload(orderData)
                .version("1.0")
                .build();
            
            sendMessage(message, orderUpdatedRoutingKey);
            log.info("Order updated event sent to queue: orderId={}, externalOrderId={}", 
                orderId, externalOrderId);
        } catch (Exception e) {
            log.error("Failed to send order updated event to queue: orderId={}", orderId, e);
            // Don't throw exception - queue failure shouldn't break the main flow
        }
    }
    
    /**
     * Generic method to send any event to queue
     * Can be extended for Fulfillment, Store, etc.
     */
    public void sendEvent(String eventType, String routingKey, UUID organizationId, 
                         UUID storeId, UUID entityId, String externalId, 
                         Map<String, Object> payload) {
        if (!queueEnabled) {
            log.debug("Queue is disabled, skipping message send");
            return;
        }
        
        try {
            QueueMessage message = QueueMessage.builder()
                .eventType(eventType)
                .timestamp(LocalDateTime.now())
                .organizationId(organizationId)
                .storeId(storeId)
                .entityId(entityId)
                .externalId(externalId)
                .payload(payload)
                .version("1.0")
                .build();
            
            sendMessage(message, routingKey);
            log.info("Event sent to queue: eventType={}, entityId={}", eventType, entityId);
        } catch (Exception e) {
            log.error("Failed to send event to queue: eventType={}, entityId={}", 
                eventType, entityId, e);
        }
    }
    
    private void sendMessage(QueueMessage message, String routingKey) {
        log.debug("Sending message to exchange={}, routingKey={}", exchange, routingKey);
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, message);
            log.debug("Message sent successfully via RabbitTemplate");
        } catch (Exception e) {
            log.error("RabbitTemplate send failed: exchange={}, routingKey={}, error={}", 
                exchange, routingKey, e.getMessage(), e);
            throw e; // Re-throw to be caught by caller
        }
    }
}
