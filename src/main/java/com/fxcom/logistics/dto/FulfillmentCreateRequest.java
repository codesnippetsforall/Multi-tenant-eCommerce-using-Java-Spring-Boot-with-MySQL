package com.fxcom.logistics.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FulfillmentCreateRequest {
    
    @NotBlank(message = "External Fulfillment ID is required")
    private String externalFulfillmentId;
    
    private FulfillmentStatus status;
    
    private String carrier;
    
    private String serviceLevel;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime shippedAt;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime deliveredAt;
    
    public enum FulfillmentStatus {
        CREATED, SHIPPED, DELIVERED, CANCELLED, FAILED, UNKNOWN
    }
}
