package com.fxcom.logistics.event;

import com.fxcom.logistics.model.Fulfillment;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class FulfillmentCreatedEvent extends ApplicationEvent {
    
    private final Fulfillment fulfillment;
    
    public FulfillmentCreatedEvent(Object source, Fulfillment fulfillment) {
        super(source);
        this.fulfillment = fulfillment;
    }
}
