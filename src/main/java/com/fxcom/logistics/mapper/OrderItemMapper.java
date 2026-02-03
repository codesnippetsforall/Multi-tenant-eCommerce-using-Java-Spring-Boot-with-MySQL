package com.fxcom.logistics.mapper;

import com.fxcom.logistics.dto.OrderItemCreateRequest;
import com.fxcom.logistics.dto.OrderItemPatchRequest;
import com.fxcom.logistics.dto.OrderItemResponse;
import com.fxcom.logistics.dto.OrderItemUpdateRequest;
import com.fxcom.logistics.model.OrderItem;
import org.springframework.stereotype.Component;

@Component
public class OrderItemMapper {
    
    public OrderItemResponse toResponse(OrderItem orderItem) {
        if (orderItem == null) {
            return null;
        }
        
        return OrderItemResponse.builder()
            .id(orderItem.getOrderItemId())
            .orgId(orderItem.getTenant().getTenantId())
            .orderId(orderItem.getOrder().getOrderId())
            .externalLineItemId(orderItem.getExternalLineItemId())
            .sku(orderItem.getSku())
            .title(orderItem.getTitle())
            .quantityOrdered(orderItem.getQuantityOrdered())
            .unitPrice(orderItem.getUnitPrice())
            .createdAt(orderItem.getCreatedAt())
            .updatedAt(orderItem.getUpdatedAt())
            .build();
    }
    
    public OrderItem toEntity(OrderItemCreateRequest request) {
        if (request == null) {
            return null;
        }
        
        return OrderItem.builder()
            .externalLineItemId(request.getExternalLineItemId())
            .sku(request.getSku())
            .title(request.getTitle())
            .quantityOrdered(request.getQuantityOrdered() != null ? request.getQuantityOrdered() : 0)
            .unitPrice(request.getUnitPrice() != null ? request.getUnitPrice() : java.math.BigDecimal.ZERO)
            .build();
    }
    
    public void updateEntity(OrderItem orderItem, OrderItemUpdateRequest request) {
        if (orderItem == null || request == null) {
            return;
        }
        
        orderItem.setExternalLineItemId(request.getExternalLineItemId());
        orderItem.setSku(request.getSku());
        orderItem.setTitle(request.getTitle());
        orderItem.setQuantityOrdered(request.getQuantityOrdered());
        orderItem.setUnitPrice(request.getUnitPrice());
    }
    
    public void patchEntity(OrderItem orderItem, OrderItemPatchRequest request) {
        if (orderItem == null || request == null) {
            return;
        }
        
        if (request.getExternalLineItemId() != null) {
            orderItem.setExternalLineItemId(request.getExternalLineItemId());
        }
        if (request.getSku() != null) {
            orderItem.setSku(request.getSku());
        }
        if (request.getTitle() != null) {
            orderItem.setTitle(request.getTitle());
        }
        if (request.getQuantityOrdered() != null) {
            orderItem.setQuantityOrdered(request.getQuantityOrdered());
        }
        if (request.getUnitPrice() != null) {
            orderItem.setUnitPrice(request.getUnitPrice());
        }
    }
}
