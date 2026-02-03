package com.fxcom.logistics.mapper;

import com.fxcom.logistics.dto.TenantCreateRequest;
import com.fxcom.logistics.dto.TenantPatchRequest;
import com.fxcom.logistics.dto.TenantResponse;
import com.fxcom.logistics.dto.TenantUpdateRequest;
import com.fxcom.logistics.model.Tenant;
import org.springframework.stereotype.Component;

@Component
public class TenantMapper {
    
    public TenantResponse toResponse(Tenant tenant) {
        if (tenant == null) {
            return null;
        }
        
        return TenantResponse.builder()
            .id(tenant.getTenantId())
            .name(tenant.getTenantName())
            .status(mapStatus(tenant.getStatus()))
            .createdAt(tenant.getCreatedAt())
            .updatedAt(tenant.getUpdatedAt())
            .build();
    }
    
    public Tenant toEntity(TenantCreateRequest request) {
        if (request == null) {
            return null;
        }
        
        Tenant.TenantStatus status = request.getStatus() != null ? 
            Tenant.TenantStatus.valueOf(request.getStatus().name()) : 
            Tenant.TenantStatus.ACTIVE;
        
        return Tenant.builder()
            .tenantName(request.getName())
            .status(status)
            .build();
    }
    
    public void updateEntity(Tenant tenant, TenantUpdateRequest request) {
        if (request == null || tenant == null) {
            return;
        }
        
        tenant.setTenantName(request.getName());
        if (request.getStatus() != null) {
            tenant.setStatus(Tenant.TenantStatus.valueOf(request.getStatus().name()));
        }
    }
    
    public void patchEntity(Tenant tenant, TenantPatchRequest request) {
        if (request == null || tenant == null) {
            return;
        }
        
        if (request.getName() != null) {
            tenant.setTenantName(request.getName());
        }
        if (request.getStatus() != null) {
            tenant.setStatus(Tenant.TenantStatus.valueOf(request.getStatus().name()));
        }
    }
    
    private TenantResponse.TenantStatus mapStatus(Tenant.TenantStatus status) {
        if (status == null) return null;
        return TenantResponse.TenantStatus.valueOf(status.name());
    }
}
