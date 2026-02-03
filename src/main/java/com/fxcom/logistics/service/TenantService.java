package com.fxcom.logistics.service;

import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.dto.TenantCreateRequest;
import com.fxcom.logistics.dto.TenantPatchRequest;
import com.fxcom.logistics.dto.TenantResponse;
import com.fxcom.logistics.dto.TenantUpdateRequest;
import com.fxcom.logistics.exception.ResourceNotFoundException;
import com.fxcom.logistics.mapper.TenantMapper;
import com.fxcom.logistics.model.Tenant;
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
public class TenantService {
    
    private final TenantRepository tenantRepository;
    private final TenantMapper tenantMapper;
    
    @Transactional
    public TenantResponse createTenant(TenantCreateRequest request) {
        log.info("Creating tenant: {}", request.getName());
        
        Tenant tenant = tenantMapper.toEntity(request);
        Tenant savedTenant = tenantRepository.save(tenant);
        
        log.info("Tenant created successfully: {}", savedTenant.getTenantId());
        return tenantMapper.toResponse(savedTenant);
    }
    
    @Transactional(readOnly = true)
    public TenantResponse getTenantById(UUID tenantId) {
        log.info("Fetching tenant by id: {}", tenantId);
        
        // Log for debugging
        log.debug("Looking for tenant with UUID: {}", tenantId);
        log.debug("Total tenants in DB: {}", tenantRepository.count());
        
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> {
                log.error("Tenant not found with id: {}. Total tenants in database: {}", 
                    tenantId, tenantRepository.count());
                return new ResourceNotFoundException("Tenant not found with id: " + tenantId);
            });
        
        log.debug("Tenant found: {}", tenant.getTenantName());
        return tenantMapper.toResponse(tenant);
    }
    
    @Transactional(readOnly = true)
    public PagedResponse<TenantResponse> searchTenants(
        Tenant.TenantStatus status,
        String name,
        LocalDateTime from,
        LocalDateTime to,
        int page,
        int size,
        String sort
    ) {
        log.info("Searching tenants with filters: status={}, name={}", status, name);
        
        Sort sortObj = parseSort(sort);
        Pageable pageable = PageRequest.of(page, size, sortObj);
        
        Page<Tenant> tenantPage = tenantRepository.searchTenants(status, name, from, to, pageable);
        
        List<TenantResponse> responses = tenantPage.getContent().stream()
            .map(tenantMapper::toResponse)
            .collect(Collectors.toList());
        
        return PagedResponse.of(responses, page, size, tenantPage.getTotalElements());
    }
    
    @Transactional
    public TenantResponse updateTenant(UUID tenantId, TenantUpdateRequest request) {
        log.info("Updating tenant: {}", tenantId);
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Tenant not found with id: " + tenantId));
        
        tenantMapper.updateEntity(tenant, request);
        Tenant updatedTenant = tenantRepository.save(tenant);
        
        return tenantMapper.toResponse(updatedTenant);
    }
    
    @Transactional
    public TenantResponse patchTenant(UUID tenantId, TenantPatchRequest request) {
        log.info("Patching tenant: {}", tenantId);
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Tenant not found with id: " + tenantId));
        
        tenantMapper.patchEntity(tenant, request);
        Tenant updatedTenant = tenantRepository.save(tenant);
        
        return tenantMapper.toResponse(updatedTenant);
    }
    
    @Transactional
    public void deleteTenant(UUID tenantId) {
        log.info("Deleting tenant: {}", tenantId);
        if (!tenantRepository.existsById(tenantId)) {
            throw new ResourceNotFoundException("Tenant not found with id: " + tenantId);
        }
        tenantRepository.deleteById(tenantId);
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
