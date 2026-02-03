package com.fxcom.logistics.service;

import com.fxcom.logistics.dto.OrderCreateRequest;
import com.fxcom.logistics.dto.OrderResponse;
import com.fxcom.logistics.event.OrderEventPublisher;
import com.fxcom.logistics.exception.ResourceNotFoundException;
import com.fxcom.logistics.mapper.OrderMapper;
import com.fxcom.logistics.model.Order;
import com.fxcom.logistics.model.Store;
import com.fxcom.logistics.model.Tenant;
import com.fxcom.logistics.queue.QueueService;
import com.fxcom.logistics.repository.OrderRepository;
import com.fxcom.logistics.repository.StoreRepository;
import com.fxcom.logistics.repository.TenantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    
    @Mock
    private OrderRepository orderRepository;
    
    @Mock
    private TenantRepository tenantRepository;
    
    @Mock
    private StoreRepository storeRepository;
    
    @Mock
    private OrderMapper orderMapper;
    
    @Mock
    private OrderEventPublisher eventPublisher;
    
    @Mock
    private QueueService queueService;
    
    @InjectMocks
    private OrderService orderService;
    
    private UUID tenantId;
    private UUID storeId;
    private UUID orderId;
    private Tenant tenant;
    private Store store;
    private Order order;
    
    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        storeId = UUID.randomUUID();
        orderId = UUID.randomUUID();
        
        tenant = Tenant.builder()
            .tenantId(tenantId)
            .tenantName("Test Tenant")
            .build();
        
        store = Store.builder()
            .storeId(storeId)
            .tenant(tenant)
            .storeCode("STORE-001")
            .storeName("Test Store")
            .build();
        
        order = Order.builder()
            .orderId(orderId)
            .tenant(tenant)
            .store(store)
            .externalOrderId("EXT-123")
            .orderTotalAmount(new BigDecimal("99.99"))
            .build();
    }
    
    @Test
    void testCreateOrder_Success() {
        // Given
        OrderCreateRequest request = OrderCreateRequest.builder()
            .orgId(tenantId)
            .websiteId(storeId)
            .externalOrderId("EXT-123")
            .orderTotal(new BigDecimal("99.99"))
            .build();
        
        OrderResponse response = OrderResponse.builder()
            .id(orderId)
            .externalOrderId("EXT-123")
            .build();
        
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));
        when(orderRepository.findByTenantTenantIdAndStoreStoreIdAndExternalOrderId(
            any(), any(), any())).thenReturn(Optional.empty());
        when(orderMapper.toEntity(any(), any(), any(), any())).thenReturn(order);
        when(orderRepository.save(any(Order.class))).thenReturn(order);
        when(orderMapper.toResponse(any(Order.class))).thenReturn(response);
        
        // When
        OrderResponse result = orderService.createOrUpdateOrder(request);
        
        // Then
        assertNotNull(result);
        assertEquals("EXT-123", result.getExternalOrderId());
        verify(orderRepository).save(any(Order.class));
        verify(eventPublisher).publishOrderCreated(any(Order.class));
    }
    
    @Test
    void testCreateOrder_TenantNotFound() {
        // Given
        OrderCreateRequest request = OrderCreateRequest.builder()
            .orgId(tenantId)
            .websiteId(storeId)
            .externalOrderId("EXT-123")
            .build();
        
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.empty());
        
        // When/Then
        assertThrows(ResourceNotFoundException.class, () -> {
            orderService.createOrUpdateOrder(request);
        });
    }
    
    @Test
    void testGetOrderById_Success() {
        // Given
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        OrderResponse response = OrderResponse.builder()
            .id(orderId)
            .build();
        when(orderMapper.toResponse(order)).thenReturn(response);
        
        // When
        OrderResponse result = orderService.getOrderById(orderId);
        
        // Then
        assertNotNull(result);
        assertEquals(orderId, result.getId());
    }
    
    @Test
    void testGetOrderById_NotFound() {
        // Given
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());
        
        // When/Then
        assertThrows(ResourceNotFoundException.class, () -> {
            orderService.getOrderById(orderId);
        });
    }
}
