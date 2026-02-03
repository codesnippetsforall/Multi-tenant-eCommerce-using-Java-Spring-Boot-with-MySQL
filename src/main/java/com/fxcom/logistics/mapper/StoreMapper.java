package com.fxcom.logistics.mapper;

import com.fxcom.logistics.dto.StoreCreateRequest;
import com.fxcom.logistics.dto.StorePatchRequest;
import com.fxcom.logistics.dto.StoreResponse;
import com.fxcom.logistics.dto.StoreUpdateRequest;
import com.fxcom.logistics.model.Store;
import org.springframework.stereotype.Component;

@Component
public class StoreMapper {
    
    public StoreResponse toResponse(Store store) {
        if (store == null) {
            return null;
        }
        
        return StoreResponse.builder()
            .id(store.getStoreId())
            .orgId(store.getTenant() != null ? store.getTenant().getTenantId() : null)
            .code(store.getStoreCode())
            .name(store.getStoreName())
            .platform(store.getPlatform())
            .domain(null) // Store entity doesn't have domain field, using null for now
            .status(store.getStatus())
            .createdAt(store.getCreatedAt())
            .updatedAt(store.getUpdatedAt())
            .build();
    }
    
    public Store toEntity(StoreCreateRequest request) {
        if (request == null) {
            return null;
        }
        
        Store.Platform platform = request.getPlatform() != null ? 
            request.getPlatform() : Store.Platform.OTHER;
        Store.StoreStatus status = request.getStatus() != null ? 
            request.getStatus() : Store.StoreStatus.ACTIVE;
        
        return Store.builder()
            .storeCode(request.getCode())
            .storeName(request.getName())
            .platform(platform)
            .status(status)
            .build();
    }
    
    public void updateEntity(Store store, StoreUpdateRequest request) {
        if (request == null || store == null) {
            return;
        }
        
        store.setStoreCode(request.getCode());
        store.setStoreName(request.getName());
        if (request.getPlatform() != null) {
            store.setPlatform(request.getPlatform());
        }
        if (request.getStatus() != null) {
            store.setStatus(request.getStatus());
        }
    }
    
    public void patchEntity(Store store, StorePatchRequest request) {
        if (request == null || store == null) {
            return;
        }
        
        if (request.getCode() != null) {
            store.setStoreCode(request.getCode());
        }
        if (request.getName() != null) {
            store.setStoreName(request.getName());
        }
        if (request.getPlatform() != null) {
            store.setPlatform(request.getPlatform());
        }
        if (request.getStatus() != null) {
            store.setStatus(request.getStatus());
        }
    }
}
