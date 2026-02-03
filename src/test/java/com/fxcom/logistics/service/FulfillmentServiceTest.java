package com.fxcom.logistics.service;

import com.fxcom.logistics.dto.FulfillmentCreateRequest;
import com.fxcom.logistics.dto.FulfillmentResponse;
import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.event.OrderEventPublisher;
import com.fxcom.logistics.exception.ResourceNotFoundException;
import com.fxcom.logistics.mapper.FulfillmentMapper;
import com.fxcom.logistics.model.Fulfillment;
import com.fxcom.logistics.model.Order;
import com.fxcom.logistics.model.Tenant;
import com.fxcom.logistics.repository.FulfillmentRepository;
import com.fxcom.logistics.repository.OrderRepository;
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
class FulfillmentServiceTest {
    
    @Mock
    private FulfillmentRepository fulfillmentRepository;
    
    @Mock
    private OrderRepository orderRepository;
    
    @Mock
    private FulfillmentMapper fulfillmentMapper;
    
    @Mock
    private OrderEventPublisher eventPublisher;
    
    @InjectMocks
    private FulfillmentService fulfillmentService;
    
    private UUID orderId;
    private UUID fulfillmentId;
    private Order order;
    private Fulfillment fulfillment;
    private FulfillmentResponse fulfillmentResponse;
    
    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
        fulfillmentId = UUID.randomUUID();
        
        // Create a tenant for the order
        Tenant tenant = Tenant.builder()
            .tenantId(UUID.randomUUID())
            .tenantName("Test Tenant")
            .status(Tenant.TenantStatus.ACTIVE)
            .build();
        
        order = Order.builder()
            .orderId(orderId)
            .externalOrderId("EXT-123")
            .tenant(tenant)  // Add tenant to prevent NPE
            .build();
        
        fulfillment = Fulfillment.builder()
            .fulfillmentId(fulfillmentId)
            .order(order)
            .externalFulfillmentId("FULF-001")
            .fulfillmentStatus(Fulfillment.FulfillmentStatus.CREATED)
            .carrier("UPS")
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        
        fulfillmentResponse = FulfillmentResponse.builder()
            .id(fulfillmentId)
            .orderId(orderId)
            .externalFulfillmentId("FULF-001")
            .status(FulfillmentResponse.FulfillmentStatus.CREATED)
            .carrier("UPS")
            .build();
    }
    
    @Test
    void testCreateFulfillment_Success() {
        // Given
        FulfillmentCreateRequest request = FulfillmentCreateRequest.builder()
            .externalFulfillmentId("FULF-001")
            .status(FulfillmentCreateRequest.FulfillmentStatus.CREATED)
            .carrier("UPS")
            .build();
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        // Mock the check for existing fulfillment (returns empty = new fulfillment)
        when(fulfillmentRepository.findByTenantTenantIdAndOrderOrderIdAndExternalFulfillmentId(
            any(UUID.class), eq(orderId), eq("FULF-001"))).thenReturn(Optional.empty());
        when(fulfillmentMapper.toEntity(any(), any())).thenReturn(fulfillment);
        when(fulfillmentRepository.save(any(Fulfillment.class))).thenReturn(fulfillment);
        when(fulfillmentMapper.toResponse(fulfillment)).thenReturn(fulfillmentResponse);
        
        // When
        FulfillmentResponse result = fulfillmentService.createFulfillment(orderId, request);
        
        // Then
        assertNotNull(result);
        assertEquals(fulfillmentId, result.getId());
        verify(fulfillmentRepository).save(any(Fulfillment.class));
        verify(eventPublisher).publishFulfillmentCreated(any(Fulfillment.class));
    }
    
    @Test
    void testCreateFulfillment_OrderNotFound() {
        // Given
        FulfillmentCreateRequest request = FulfillmentCreateRequest.builder()
            .externalFulfillmentId("FULF-001")
            .build();
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());
        
        // When/Then
        assertThrows(ResourceNotFoundException.class, () -> {
            fulfillmentService.createFulfillment(orderId, request);
        });
    }
    
    @Test
    void testGetFulfillmentById_Success() {
        // Given
        when(fulfillmentRepository.findById(fulfillmentId)).thenReturn(Optional.of(fulfillment));
        when(fulfillmentMapper.toResponse(fulfillment)).thenReturn(fulfillmentResponse);
        
        // When
        FulfillmentResponse result = fulfillmentService.getFulfillmentById(orderId, fulfillmentId);
        
        // Then
        assertNotNull(result);
        assertEquals(fulfillmentId, result.getId());
    }
    
    @Test
    void testGetFulfillmentById_NotFound() {
        // Given
        when(fulfillmentRepository.findById(fulfillmentId)).thenReturn(Optional.empty());
        
        // When/Then
        assertThrows(ResourceNotFoundException.class, () -> {
            fulfillmentService.getFulfillmentById(orderId, fulfillmentId);
        });
    }
    
    @Test
    void testListFulfillments_Success() {
        // Given
        List<Fulfillment> fulfillments = Arrays.asList(fulfillment);
        Page<Fulfillment> fulfillmentPage = new PageImpl<>(fulfillments, PageRequest.of(0, 10), 1);
        
        when(fulfillmentRepository.findByOrderIdWithFilters(
            eq(orderId), any(), any(), any(), any(), any(Pageable.class)))
            .thenReturn(fulfillmentPage);
        when(fulfillmentMapper.toResponse(fulfillment)).thenReturn(fulfillmentResponse);
        
        // When
        PagedResponse<FulfillmentResponse> result = fulfillmentService.listFulfillments(
            orderId, null, null, null, null, 0, 10, "updatedAt,desc");
        
        // Then
        assertNotNull(result);
        assertEquals(1, result.getData().size());
    }
    
    @Test
    void testDeleteFulfillment_Success() {
        // Given
        when(fulfillmentRepository.findById(fulfillmentId)).thenReturn(Optional.of(fulfillment));
        
        // When
        fulfillmentService.deleteFulfillment(orderId, fulfillmentId);
        
        // Then
        verify(fulfillmentRepository).deleteById(fulfillmentId);
    }
}
