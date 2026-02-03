package com.fxcom.logistics.service;

import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.dto.StoreCreateRequest;
import com.fxcom.logistics.dto.StorePatchRequest;
import com.fxcom.logistics.dto.StoreResponse;
import com.fxcom.logistics.dto.StoreUpdateRequest;
import com.fxcom.logistics.exception.ResourceNotFoundException;
import com.fxcom.logistics.mapper.StoreMapper;
import com.fxcom.logistics.model.Store;
import com.fxcom.logistics.model.Tenant;
import com.fxcom.logistics.repository.StoreRepository;
import com.fxcom.logistics.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class StoreService {
    
    private final StoreRepository storeRepository;
    private final TenantRepository tenantRepository;
    private final StoreMapper storeMapper;
    
    @Transactional
    public StoreResponse createStore(UUID orgId, StoreCreateRequest request) {
        log.info("Creating store for organization: {}", orgId);
        
        Tenant tenant = tenantRepository.findById(orgId)
            .orElseThrow(() -> new ResourceNotFoundException("error.tenant.not.found", orgId));
        
        Store store = storeMapper.toEntity(request);
        store.setTenant(tenant);
        Store savedStore = storeRepository.save(store);
        
        log.info("Store created successfully: {}", savedStore.getStoreId());
        return storeMapper.toResponse(savedStore);
    }
    
    @Transactional(readOnly = true)
    public StoreResponse getStoreById(UUID orgId, UUID storeId) {
        log.info("Fetching store by id: {} for organization: {}", storeId, orgId);
        
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new ResourceNotFoundException("error.store.not.found", storeId));
        
        // Verify store belongs to organization
        if (!store.getTenant().getTenantId().equals(orgId)) {
            throw new ResourceNotFoundException("error.store.not.found", storeId);
        }
        
        return storeMapper.toResponse(store);
    }
    
    @Transactional(readOnly = true)
    public PagedResponse<StoreResponse> searchStores(
        UUID orgId,
        Store.StoreStatus status,
        Store.Platform platform,
        String code,
        String domain,
        LocalDateTime from,
        LocalDateTime to,
        int page,
        int size,
        String sort
    ) {
        log.info("Searching stores for organization: {} with filters: status={}, platform={}", 
            orgId, status, platform);
        
        Sort sortObj = parseSort(sort);
        Pageable pageable = PageRequest.of(page, size, sortObj);
        
        Page<Store> storePage = storeRepository.findByTenantIdWithFilters(
            orgId, status, platform, code, from, to, pageable);
        
        List<StoreResponse> responses = storePage.getContent().stream()
            .map(storeMapper::toResponse)
            .collect(Collectors.toList());
        
        return PagedResponse.of(responses, page, size, storePage.getTotalElements());
    }
    
    @Transactional(readOnly = true)
    public PagedResponse<StoreResponse> searchStoresByCodeOrDomain(
        UUID orgId,
        UUID websiteId,
        String code,
        String domain,
        int page,
        int size
    ) {
        log.info("Searching stores by code/domain for organization: {}", orgId);
        
        Pageable pageable = PageRequest.of(page, size);
        
        // If websiteId is provided, return that specific store
        if (websiteId != null) {
            Store store = storeRepository.findById(websiteId)
                .orElseThrow(() -> new ResourceNotFoundException("error.store.not.found", websiteId));
            
            if (!store.getTenant().getTenantId().equals(orgId)) {
                throw new ResourceNotFoundException("error.store.not.found", websiteId);
            }
            
            return PagedResponse.of(List.of(storeMapper.toResponse(store)), page, size, 1L);
        }
        
        // Search by code or domain
        Page<Store> storePage;
        if (code != null) {
            storePage = storeRepository.findByTenantIdWithFilters(
                orgId, null, null, code, null, null, pageable);
        } else {
            // Domain search - Store entity doesn't have domain, so return empty for now
            storePage = Page.empty(pageable);
        }
        
        List<StoreResponse> responses = storePage.getContent().stream()
            .map(storeMapper::toResponse)
            .collect(Collectors.toList());
        
        return PagedResponse.of(responses, page, size, storePage.getTotalElements());
    }
    
    @Transactional
    public StoreResponse updateStore(UUID orgId, UUID storeId, StoreUpdateRequest request) {
        log.info("Updating store: {} for organization: {}", storeId, orgId);
        
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new ResourceNotFoundException("error.store.not.found", storeId));
        
        // Verify store belongs to organization
        if (!store.getTenant().getTenantId().equals(orgId)) {
            throw new ResourceNotFoundException("error.store.not.found", storeId);
        }
        
        storeMapper.updateEntity(store, request);
        Store updatedStore = storeRepository.save(store);
        
        return storeMapper.toResponse(updatedStore);
    }
    
    @Transactional
    public StoreResponse patchStore(UUID orgId, UUID storeId, StorePatchRequest request) {
        log.info("Patching store: {} for organization: {}", storeId, orgId);
        
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new ResourceNotFoundException("error.store.not.found", storeId));
        
        // Verify store belongs to organization
        if (!store.getTenant().getTenantId().equals(orgId)) {
            throw new ResourceNotFoundException("error.store.not.found", storeId);
        }
        
        storeMapper.patchEntity(store, request);
        Store updatedStore = storeRepository.save(store);
        
        return storeMapper.toResponse(updatedStore);
    }
    
    @Transactional
    public void deleteStore(UUID orgId, UUID storeId) {
        log.info("Deleting store: {} for organization: {}", storeId, orgId);
        
        Store store = storeRepository.findById(storeId)
            .orElseThrow(() -> new ResourceNotFoundException("error.store.not.found", storeId));
        
        // Verify store belongs to organization
        if (!store.getTenant().getTenantId().equals(orgId)) {
            throw new ResourceNotFoundException("error.store.not.found", storeId);
        }
        
        storeRepository.deleteById(storeId);
    }
    
    private Sort parseSort(String sort) {
        if (sort == null || sort.isEmpty()) {
            return Sort.by(Sort.Direction.DESC, "updatedAt");
        }
        
        String[] parts = sort.split(",");
        String field = parts[0];
        Sort.Direction direction = parts.length > 1 && "asc".equalsIgnoreCase(parts[1]) 
            ? Sort.Direction.ASC : Sort.Direction.DESC;
        
        return Sort.by(direction, field);
    }
}
