package com.fxcom.logistics.mapper;

import com.fxcom.logistics.dto.FulfillmentCreateRequest;
import com.fxcom.logistics.dto.FulfillmentResponse;
import com.fxcom.logistics.model.Fulfillment;
import org.springframework.stereotype.Component;

@Component
public class FulfillmentMapper {
    
    public FulfillmentResponse toResponse(Fulfillment fulfillment) {
        if (fulfillment == null) {
            return null;
        }
        
        return FulfillmentResponse.builder()
            .id(fulfillment.getFulfillmentId())
            .orderId(fulfillment.getOrder().getOrderId())
            .externalFulfillmentId(fulfillment.getExternalFulfillmentId())
            .status(mapFulfillmentStatus(fulfillment.getFulfillmentStatus()))
            .carrier(fulfillment.getCarrier())
            .serviceLevel(fulfillment.getServiceLevel())
            .shippedAt(fulfillment.getShippedAt())
            .deliveredAt(fulfillment.getDeliveredAt())
            .createdAt(fulfillment.getCreatedAt())
            .updatedAt(fulfillment.getUpdatedAt())
            .build();
    }
    
    public Fulfillment toEntity(FulfillmentCreateRequest request, 
                                Fulfillment.FulfillmentStatus defaultStatus) {
        if (request == null) {
            return null;
        }
        
        return Fulfillment.builder()
            .externalFulfillmentId(request.getExternalFulfillmentId())
            .fulfillmentStatus(request.getStatus() != null ? 
                mapFulfillmentStatus(request.getStatus()) : defaultStatus)
            .carrier(request.getCarrier())
            .serviceLevel(request.getServiceLevel())
            .shippedAt(request.getShippedAt())
            .deliveredAt(request.getDeliveredAt())
            .build();
    }
    
    private FulfillmentResponse.FulfillmentStatus mapFulfillmentStatus(Fulfillment.FulfillmentStatus status) {
        if (status == null) return null;
        return FulfillmentResponse.FulfillmentStatus.valueOf(status.name());
    }
    
    private Fulfillment.FulfillmentStatus mapFulfillmentStatus(FulfillmentCreateRequest.FulfillmentStatus status) {
        if (status == null) return null;
        return Fulfillment.FulfillmentStatus.valueOf(status.name());
    }
}
