package com.fxcom.logistics.service;

import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.dto.TenantCreateRequest;
import com.fxcom.logistics.dto.TenantResponse;
import com.fxcom.logistics.dto.TenantUpdateRequest;
import com.fxcom.logistics.exception.ResourceNotFoundException;
import com.fxcom.logistics.mapper.TenantMapper;
import com.fxcom.logistics.model.Tenant;
import com.fxcom.logistics.repository.TenantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TenantServiceTest {
    
    @Mock
    private TenantRepository tenantRepository;
    
    @Mock
    private TenantMapper tenantMapper;
    
    @InjectMocks
    private TenantService tenantService;
    
    private UUID tenantId;
    private Tenant tenant;
    private TenantResponse tenantResponse;
    
    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        
        tenant = Tenant.builder()
            .tenantId(tenantId)
            .tenantName("Test Tenant")
            .status(Tenant.TenantStatus.ACTIVE)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        
        tenantResponse = TenantResponse.builder()
            .id(tenantId)
            .name("Test Tenant")
            .status(TenantResponse.TenantStatus.ACTIVE)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
    }
    
    @Test
    void testCreateTenant_Success() {
        // Given
        TenantCreateRequest request = TenantCreateRequest.builder()
            .name("New Tenant")
            .status(TenantCreateRequest.TenantStatus.ACTIVE)
            .build();
        
        when(tenantMapper.toEntity(request)).thenReturn(tenant);
        when(tenantRepository.save(any(Tenant.class))).thenReturn(tenant);
        when(tenantMapper.toResponse(tenant)).thenReturn(tenantResponse);
        
        // When
        TenantResponse result = tenantService.createTenant(request);
        
        // Then
        assertNotNull(result);
        assertEquals(tenantId, result.getId());
        verify(tenantRepository).save(any(Tenant.class));
    }
    
    @Test
    void testGetTenantById_Success() {
        // Given
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(tenantMapper.toResponse(tenant)).thenReturn(tenantResponse);
        
        // When
        TenantResponse result = tenantService.getTenantById(tenantId);
        
        // Then
        assertNotNull(result);
        assertEquals(tenantId, result.getId());
        verify(tenantRepository).findById(tenantId);
    }
    
    @Test
    void testGetTenantById_NotFound() {
        // Given
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.empty());
        
        // When/Then
        assertThrows(ResourceNotFoundException.class, () -> {
            tenantService.getTenantById(tenantId);
        });
    }
    
    @Test
    void testSearchTenants_Success() {
        // Given
        List<Tenant> tenants = Arrays.asList(tenant);
        Page<Tenant> tenantPage = new PageImpl<>(tenants, PageRequest.of(0, 10), 1);
        
        when(tenantRepository.searchTenants(any(), any(), any(), any(), any(Pageable.class)))
            .thenReturn(tenantPage);
        when(tenantMapper.toResponse(tenant)).thenReturn(tenantResponse);
        
        // When
        PagedResponse<TenantResponse> result = tenantService.searchTenants(
            null, null, null, null, 0, 10, "updatedAt,desc");
        
        // Then
        assertNotNull(result);
        assertEquals(1, result.getData().size());
        assertEquals(1L, result.getTotalElements());
    }
    
    @Test
    void testUpdateTenant_Success() {
        // Given
        TenantUpdateRequest request = TenantUpdateRequest.builder()
            .name("Updated Tenant")
            .status(TenantUpdateRequest.TenantStatus.ACTIVE)
            .build();
        
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(tenantRepository.save(tenant)).thenReturn(tenant);
        when(tenantMapper.toResponse(tenant)).thenReturn(tenantResponse);
        
        // When
        TenantResponse result = tenantService.updateTenant(tenantId, request);
        
        // Then
        assertNotNull(result);
        verify(tenantMapper).updateEntity(tenant, request);
        verify(tenantRepository).save(tenant);
    }
    
    @Test
    void testPatchTenant_Success() {
        // Given
        com.fxcom.logistics.dto.TenantPatchRequest request = 
            com.fxcom.logistics.dto.TenantPatchRequest.builder()
                .status(com.fxcom.logistics.dto.TenantPatchRequest.TenantStatus.INACTIVE)
                .build();
        
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(tenantRepository.save(tenant)).thenReturn(tenant);
        when(tenantMapper.toResponse(tenant)).thenReturn(tenantResponse);
        
        // When
        TenantResponse result = tenantService.patchTenant(tenantId, request);
        
        // Then
        assertNotNull(result);
        verify(tenantMapper).patchEntity(tenant, request);
        verify(tenantRepository).save(tenant);
    }
    
    @Test
    void testDeleteTenant_Success() {
        // Given
        when(tenantRepository.existsById(tenantId)).thenReturn(true);
        
        // When
        tenantService.deleteTenant(tenantId);
        
        // Then
        verify(tenantRepository).deleteById(tenantId);
    }
    
    @Test
    void testDeleteTenant_NotFound() {
        // Given
        when(tenantRepository.existsById(tenantId)).thenReturn(false);
        
        // When/Then
        assertThrows(ResourceNotFoundException.class, () -> {
            tenantService.deleteTenant(tenantId);
        });
    }
}
