package com.fxcom.logistics.service;

import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.dto.StoreCreateRequest;
import com.fxcom.logistics.dto.StoreResponse;
import com.fxcom.logistics.dto.StoreUpdateRequest;
import com.fxcom.logistics.exception.ResourceNotFoundException;
import com.fxcom.logistics.mapper.StoreMapper;
import com.fxcom.logistics.model.Store;
import com.fxcom.logistics.model.Tenant;
import com.fxcom.logistics.repository.StoreRepository;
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
class StoreServiceTest {
    
    @Mock
    private StoreRepository storeRepository;
    
    @Mock
    private TenantRepository tenantRepository;
    
    @Mock
    private StoreMapper storeMapper;
    
    @InjectMocks
    private StoreService storeService;
    
    private UUID orgId;
    private UUID storeId;
    private Tenant tenant;
    private Store store;
    private StoreResponse storeResponse;
    
    @BeforeEach
    void setUp() {
        orgId = UUID.randomUUID();
        storeId = UUID.randomUUID();
        
        tenant = Tenant.builder()
            .tenantId(orgId)
            .tenantName("Test Tenant")
            .build();
        
        store = Store.builder()
            .storeId(storeId)
            .tenant(tenant)
            .storeCode("STORE-001")
            .storeName("Test Store")
            .platform(Store.Platform.SHOPIFY)
            .status(Store.StoreStatus.ACTIVE)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        
        storeResponse = StoreResponse.builder()
            .id(storeId)
            .orgId(orgId)
            .code("STORE-001")
            .name("Test Store")
            .platform(Store.Platform.SHOPIFY)
            .status(Store.StoreStatus.ACTIVE)
            .build();
    }
    
    @Test
    void testCreateStore_Success() {
        // Given
        StoreCreateRequest request = StoreCreateRequest.builder()
            .code("STORE-001")
            .name("Test Store")
            .platform(Store.Platform.SHOPIFY)
            .build();
        
        when(tenantRepository.findById(orgId)).thenReturn(Optional.of(tenant));
        when(storeMapper.toEntity(request)).thenReturn(store);
        when(storeRepository.save(any(Store.class))).thenReturn(store);
        when(storeMapper.toResponse(store)).thenReturn(storeResponse);
        
        // When
        StoreResponse result = storeService.createStore(orgId, request);
        
        // Then
        assertNotNull(result);
        assertEquals(storeId, result.getId());
        verify(storeRepository).save(any(Store.class));
    }
    
    @Test
    void testCreateStore_TenantNotFound() {
        // Given
        StoreCreateRequest request = StoreCreateRequest.builder()
            .code("STORE-001")
            .name("Test Store")
            .build();
        
        when(tenantRepository.findById(orgId)).thenReturn(Optional.empty());
        
        // When/Then
        assertThrows(ResourceNotFoundException.class, () -> {
            storeService.createStore(orgId, request);
        });
    }
    
    @Test
    void testGetStoreById_Success() {
        // Given
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));
        when(storeMapper.toResponse(store)).thenReturn(storeResponse);
        
        // When
        StoreResponse result = storeService.getStoreById(orgId, storeId);
        
        // Then
        assertNotNull(result);
        assertEquals(storeId, result.getId());
    }
    
    @Test
    void testGetStoreById_NotFound() {
        // Given
        when(storeRepository.findById(storeId)).thenReturn(Optional.empty());
        
        // When/Then
        assertThrows(ResourceNotFoundException.class, () -> {
            storeService.getStoreById(orgId, storeId);
        });
    }
    
    @Test
    void testGetStoreById_WrongOrganization() {
        // Given
        UUID wrongOrgId = UUID.randomUUID();
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));
        
        // When/Then
        assertThrows(ResourceNotFoundException.class, () -> {
            storeService.getStoreById(wrongOrgId, storeId);
        });
    }
    
    @Test
    void testSearchStores_Success() {
        // Given
        List<Store> stores = Arrays.asList(store);
        Page<Store> storePage = new PageImpl<>(stores, PageRequest.of(0, 10), 1);
        
        when(storeRepository.findByTenantIdWithFilters(any(), any(), any(), any(), any(), any(), any(Pageable.class)))
            .thenReturn(storePage);
        when(storeMapper.toResponse(store)).thenReturn(storeResponse);
        
        // When
        PagedResponse<StoreResponse> result = storeService.searchStores(
            orgId, null, null, null, null, null, null, 0, 10, "updatedAt,desc");
        
        // Then
        assertNotNull(result);
        assertEquals(1, result.getData().size());
    }
    
    @Test
    void testUpdateStore_Success() {
        // Given
        StoreUpdateRequest request = StoreUpdateRequest.builder()
            .code("UPDATED-001")
            .name("Updated Store")
            .platform(Store.Platform.SHOPIFY)
            .status(Store.StoreStatus.ACTIVE)
            .build();
        
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));
        when(storeRepository.save(store)).thenReturn(store);
        when(storeMapper.toResponse(store)).thenReturn(storeResponse);
        
        // When
        StoreResponse result = storeService.updateStore(orgId, storeId, request);
        
        // Then
        assertNotNull(result);
        verify(storeMapper).updateEntity(store, request);
        verify(storeRepository).save(store);
    }
    
    @Test
    void testDeleteStore_Success() {
        // Given
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));
        
        // When
        storeService.deleteStore(orgId, storeId);
        
        // Then
        verify(storeRepository).deleteById(storeId);
    }
}
