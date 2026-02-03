package com.fxcom.logistics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItemCreateRequest {
    
    @NotBlank(message = "External Line Item ID is required")
    @Size(max = 128, message = "External Line Item ID must not exceed 128 characters")
    private String externalLineItemId;
    
    @Size(max = 128, message = "SKU must not exceed 128 characters")
    private String sku;
    
    @Size(max = 512, message = "Title must not exceed 512 characters")
    private String title;
    
    @NotNull(message = "Quantity ordered is required")
    @Positive(message = "Quantity ordered must be positive")
    private Integer quantityOrdered;
    
    @NotNull(message = "Unit price is required")
    @PositiveOrZero(message = "Unit price must be positive or zero")
    private BigDecimal unitPrice;
}
