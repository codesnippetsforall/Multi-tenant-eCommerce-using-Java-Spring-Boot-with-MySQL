package com.fxcom.logistics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TenantCreateRequest {
    
    @NotBlank(message = "Tenant name is required")
    @Size(min = 2, message = "Tenant name must be at least 2 characters")
    private String name;
    
    private TenantStatus status;
    
    public enum TenantStatus {
        ACTIVE, INACTIVE
    }
}
