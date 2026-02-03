package com.fxcom.logistics.mapper;

import com.fxcom.logistics.dto.OrderCreateRequest;
import com.fxcom.logistics.dto.OrderResponse;
import com.fxcom.logistics.model.Order;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {
    
    public OrderResponse toResponse(Order order) {
        if (order == null) {
            return null;
        }
        
        return OrderResponse.builder()
            .id(order.getOrderId())
            .orgId(order.getTenant().getTenantId())
            .websiteId(order.getStore().getStoreId())
            .externalOrderId(order.getExternalOrderId())
            .externalOrderNumber(order.getExternalOrderNumber())
            .status(mapOrderStatus(order.getOrderStatus()))
            .financialStatus(mapFinancialStatus(order.getFinancialStatus()))
            .fulfillmentStatus(mapFulfillmentStatus(order.getFulfillmentStatus()))
            .customerEmail(order.getCustomerEmail())
            .orderTotal(order.getOrderTotalAmount())
            .currency(order.getCurrency())
            .orderCreatedAt(order.getOrderCreatedAt())
            .orderUpdatedAt(order.getOrderUpdatedAt())
            .ingestedAt(order.getIngestedAt())
            .createdAt(order.getIngestedAt())
            .updatedAt(order.getOrderUpdatedAt())
            .build();
    }
    
    public Order toEntity(OrderCreateRequest request, Order.OrderStatus defaultStatus,
                          Order.FinancialStatus defaultFinancialStatus,
                          Order.FulfillmentOverallStatus defaultFulfillmentStatus) {
        if (request == null) {
            return null;
        }
        
        return Order.builder()
            .externalOrderId(request.getExternalOrderId())
            .externalOrderNumber(request.getExternalOrderNumber())
            .orderStatus(request.getStatus() != null ? 
                mapOrderStatus(request.getStatus()) : defaultStatus)
            .financialStatus(request.getFinancialStatus() != null ? 
                mapFinancialStatus(request.getFinancialStatus()) : defaultFinancialStatus)
            .fulfillmentStatus(request.getFulfillmentStatus() != null ? 
                mapFulfillmentStatus(request.getFulfillmentStatus()) : defaultFulfillmentStatus)
            .customerEmail(request.getCustomerEmail())
            .orderTotalAmount(request.getOrderTotal() != null ? request.getOrderTotal() : java.math.BigDecimal.ZERO)
            .currency(request.getCurrency())
            .orderCreatedAt(request.getOrderCreatedAt())
            .orderUpdatedAt(request.getOrderUpdatedAt())
            .build();
    }
    
    private OrderResponse.OrderStatus mapOrderStatus(Order.OrderStatus status) {
        if (status == null) return null;
        return OrderResponse.OrderStatus.valueOf(status.name());
    }
    
    private Order.OrderStatus mapOrderStatus(OrderCreateRequest.OrderStatus status) {
        if (status == null) return null;
        return Order.OrderStatus.valueOf(status.name());
    }
    
    private OrderResponse.FinancialStatus mapFinancialStatus(Order.FinancialStatus status) {
        if (status == null) return null;
        return OrderResponse.FinancialStatus.valueOf(status.name());
    }
    
    private Order.FinancialStatus mapFinancialStatus(OrderCreateRequest.FinancialStatus status) {
        if (status == null) return null;
        return Order.FinancialStatus.valueOf(status.name());
    }
    
    private OrderResponse.FulfillmentOverallStatus mapFulfillmentStatus(Order.FulfillmentOverallStatus status) {
        if (status == null) return null;
        return OrderResponse.FulfillmentOverallStatus.valueOf(status.name());
    }
    
    private Order.FulfillmentOverallStatus mapFulfillmentStatus(OrderCreateRequest.FulfillmentOverallStatus status) {
        if (status == null) return null;
        return Order.FulfillmentOverallStatus.valueOf(status.name());
    }
}
