package com.fxcom.logistics.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class OrderEventListener {
    
    @EventListener
    @Async
    public void handleOrderCreated(OrderCreatedEvent event) {
        log.info("Processing OrderCreatedEvent for order: {}", event.getOrder().getOrderId());
        // Add your business logic here, e.g., send notifications, update analytics, etc.
        try {
            // Simulate async processing
            Thread.sleep(100);
            log.info("OrderCreatedEvent processed successfully for order: {}", event.getOrder().getOrderId());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Error processing OrderCreatedEvent", e);
        }
    }
    
    @EventListener
    @Async
    public void handleFulfillmentCreated(FulfillmentCreatedEvent event) {
        log.info("Processing FulfillmentCreatedEvent for fulfillment: {}", event.getFulfillment().getFulfillmentId());
        // Add your business logic here, e.g., trigger tracking updates, send notifications, etc.
        try {
            // Simulate async processing
            Thread.sleep(100);
            log.info("FulfillmentCreatedEvent processed successfully for fulfillment: {}", 
                event.getFulfillment().getFulfillmentId());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Error processing FulfillmentCreatedEvent", e);
        }
    }
}
