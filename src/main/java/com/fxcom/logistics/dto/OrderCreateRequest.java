package com.fxcom.logistics.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderCreateRequest {
    
    @NotNull(message = "Organization ID is required")
    private UUID orgId;
    
    @NotNull(message = "Website ID is required")
    private UUID websiteId;
    
    @NotNull(message = "External Order ID is required")
    private String externalOrderId;
    
    private String externalOrderNumber;
    
    private OrderStatus status;
    
    private FinancialStatus financialStatus;
    
    private FulfillmentOverallStatus fulfillmentStatus;
    
    @Email(message = "Invalid email format")
    private String customerEmail;
    
    @PositiveOrZero(message = "Order total must be positive or zero")
    private BigDecimal orderTotal;
    
    private String currency;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime orderCreatedAt;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime orderUpdatedAt;
    
    public enum OrderStatus {
        CREATED, CANCELLED, CLOSED
    }
    
    public enum FinancialStatus {
        UNKNOWN, PENDING, PAID, PARTIALLY_PAID, REFUNDED, PARTIALLY_REFUNDED, VOIDED
    }
    
    public enum FulfillmentOverallStatus {
        UNFULFILLED, PARTIAL, FULFILLED, CANCELLED, UNKNOWN
    }
}
