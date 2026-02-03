package com.fxcom.logistics.event;

import com.fxcom.logistics.model.Fulfillment;
import com.fxcom.logistics.model.Order;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventPublisher {
    
    private final ApplicationEventPublisher eventPublisher;
    
    public void publishOrderCreated(Order order) {
        log.info("Publishing OrderCreatedEvent for order: {}", order.getOrderId());
        OrderCreatedEvent event = new OrderCreatedEvent(this, order);
        eventPublisher.publishEvent(event);
    }
    
    public void publishFulfillmentCreated(Fulfillment fulfillment) {
        log.info("Publishing FulfillmentCreatedEvent for fulfillment: {}", fulfillment.getFulfillmentId());
        FulfillmentCreatedEvent event = new FulfillmentCreatedEvent(this, fulfillment);
        eventPublisher.publishEvent(event);
    }
}
