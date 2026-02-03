package com.fxcom.logistics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TenantUpdateRequest {
    
    @NotBlank(message = "Tenant name is required")
    @Size(min = 2, message = "Tenant name must be at least 2 characters")
    private String name;
    
    @NotNull(message = "Status is required")
    private TenantStatus status;
    
    public enum TenantStatus {
        ACTIVE, INACTIVE
    }
}
