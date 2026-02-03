package com.fxcom.logistics.service;

import com.fxcom.logistics.dto.OrderItemCreateRequest;
import com.fxcom.logistics.dto.OrderItemPatchRequest;
import com.fxcom.logistics.dto.OrderItemResponse;
import com.fxcom.logistics.dto.OrderItemUpdateRequest;
import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.exception.ResourceNotFoundException;
import com.fxcom.logistics.mapper.OrderItemMapper;
import com.fxcom.logistics.model.Order;
import com.fxcom.logistics.model.OrderItem;
import com.fxcom.logistics.model.Tenant;
import com.fxcom.logistics.repository.OrderItemRepository;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderItemServiceTest {
    
    @Mock
    private OrderItemRepository orderItemRepository;
    
    @Mock
    private OrderRepository orderRepository;
    
    @Mock
    private OrderItemMapper orderItemMapper;
    
    @InjectMocks
    private OrderItemService orderItemService;
    
    private UUID orderId;
    private UUID orderItemId;
    private UUID tenantId;
    private Order order;
    private OrderItem orderItem;
    private OrderItemResponse orderItemResponse;
    private Tenant tenant;
    
    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
        orderItemId = UUID.randomUUID();
        tenantId = UUID.randomUUID();
        
        tenant = Tenant.builder()
            .tenantId(tenantId)
            .tenantName("Test Tenant")
            .status(Tenant.TenantStatus.ACTIVE)
            .build();
        
        order = Order.builder()
            .orderId(orderId)
            .externalOrderId("EXT-123")
            .tenant(tenant)
            .build();
        
        orderItem = OrderItem.builder()
            .orderItemId(orderItemId)
            .order(order)
            .tenant(tenant)
            .externalLineItemId("LINE-001")
            .sku("SKU-123")
            .title("Test Product")
            .quantityOrdered(2)
            .unitPrice(new BigDecimal("29.99"))
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        
        orderItemResponse = OrderItemResponse.builder()
            .id(orderItemId)
            .orderId(orderId)
            .orgId(tenantId)
            .externalLineItemId("LINE-001")
            .sku("SKU-123")
            .title("Test Product")
            .quantityOrdered(2)
            .unitPrice(new BigDecimal("29.99"))
            .build();
    }
    
    @Test
    void testCreateOrderItem_Success() {
        // Given
        OrderItemCreateRequest request = OrderItemCreateRequest.builder()
            .externalLineItemId("LINE-001")
            .sku("SKU-123")
            .title("Test Product")
            .quantityOrdered(2)
            .unitPrice(new BigDecimal("29.99"))
            .build();
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(orderItemRepository.findByTenantTenantIdAndOrderOrderIdAndExternalLineItemId(
            tenantId, orderId, "LINE-001")).thenReturn(Optional.empty());
        when(orderItemMapper.toEntity(request)).thenReturn(orderItem);
        when(orderItemRepository.save(any(OrderItem.class))).thenReturn(orderItem);
        when(orderItemMapper.toResponse(orderItem)).thenReturn(orderItemResponse);
        
        // When
        OrderItemResponse result = orderItemService.createOrderItem(orderId, request);
        
        // Then
        assertNotNull(result);
        assertEquals(orderItemId, result.getId());
        assertEquals("LINE-001", result.getExternalLineItemId());
        verify(orderRepository).findById(orderId);
        verify(orderItemRepository).save(any(OrderItem.class));
    }
    
    @Test
    void testCreateOrderItem_OrderNotFound() {
        // Given
        OrderItemCreateRequest request = OrderItemCreateRequest.builder()
            .externalLineItemId("LINE-001")
            .build();
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());
        
        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> {
            orderItemService.createOrderItem(orderId, request);
        });
        
        verify(orderRepository).findById(orderId);
        verify(orderItemRepository, never()).save(any());
    }
    
    @Test
    void testGetOrderItemById_Success() {
        // Given
        when(orderItemRepository.findByOrderOrderIdAndOrderItemId(orderId, orderItemId))
            .thenReturn(Optional.of(orderItem));
        when(orderItemMapper.toResponse(orderItem)).thenReturn(orderItemResponse);
        
        // When
        OrderItemResponse result = orderItemService.getOrderItemById(orderId, orderItemId);
        
        // Then
        assertNotNull(result);
        assertEquals(orderItemId, result.getId());
        verify(orderItemRepository).findByOrderOrderIdAndOrderItemId(orderId, orderItemId);
    }
    
    @Test
    void testGetOrderItemById_NotFound() {
        // Given
        when(orderItemRepository.findByOrderOrderIdAndOrderItemId(orderId, orderItemId))
            .thenReturn(Optional.empty());
        
        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> {
            orderItemService.getOrderItemById(orderId, orderItemId);
        });
    }
    
    @Test
    void testListOrderItems_Success() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        List<OrderItem> orderItems = Arrays.asList(orderItem);
        Page<OrderItem> orderItemPage = new PageImpl<>(orderItems, pageable, 1);
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(orderItemRepository.searchOrderItems(
            eq(tenantId), eq(orderId), isNull(), isNull(), any(Pageable.class)))
            .thenReturn(orderItemPage);
        when(orderItemMapper.toResponse(orderItem)).thenReturn(orderItemResponse);
        
        // When
        PagedResponse<OrderItemResponse> result = orderItemService.listOrderItems(
            orderId, null, null, 0, 10, "updatedAt,desc");
        
        // Then
        assertNotNull(result);
        assertEquals(1, result.getData().size());
        assertEquals(1, result.getTotalElements());
        verify(orderRepository).findById(orderId);
    }
    
    @Test
    void testUpdateOrderItem_Success() {
        // Given
        OrderItemUpdateRequest request = OrderItemUpdateRequest.builder()
            .externalLineItemId("LINE-002")
            .sku("SKU-456")
            .title("Updated Product")
            .quantityOrdered(3)
            .unitPrice(new BigDecimal("39.99"))
            .build();
        
        when(orderItemRepository.findByOrderOrderIdAndOrderItemId(orderId, orderItemId))
            .thenReturn(Optional.of(orderItem));
        when(orderItemRepository.save(orderItem)).thenReturn(orderItem);
        when(orderItemMapper.toResponse(orderItem)).thenReturn(orderItemResponse);
        
        // When
        OrderItemResponse result = orderItemService.updateOrderItem(orderId, orderItemId, request);
        
        // Then
        assertNotNull(result);
        verify(orderItemMapper).updateEntity(orderItem, request);
        verify(orderItemRepository).save(orderItem);
    }
    
    @Test
    void testPatchOrderItem_Success() {
        // Given
        OrderItemPatchRequest request = OrderItemPatchRequest.builder()
            .quantityOrdered(5)
            .unitPrice(new BigDecimal("49.99"))
            .build();
        
        when(orderItemRepository.findByOrderOrderIdAndOrderItemId(orderId, orderItemId))
            .thenReturn(Optional.of(orderItem));
        when(orderItemRepository.save(orderItem)).thenReturn(orderItem);
        when(orderItemMapper.toResponse(orderItem)).thenReturn(orderItemResponse);
        
        // When
        OrderItemResponse result = orderItemService.patchOrderItem(orderId, orderItemId, request);
        
        // Then
        assertNotNull(result);
        verify(orderItemMapper).patchEntity(orderItem, request);
        verify(orderItemRepository).save(orderItem);
    }
    
    @Test
    void testDeleteOrderItem_Success() {
        // Given
        when(orderItemRepository.findByOrderOrderIdAndOrderItemId(orderId, orderItemId))
            .thenReturn(Optional.of(orderItem));
        
        // When
        orderItemService.deleteOrderItem(orderId, orderItemId);
        
        // Then
        verify(orderItemRepository).delete(orderItem);
    }
    
    @Test
    void testDeleteOrderItem_NotFound() {
        // Given
        when(orderItemRepository.findByOrderOrderIdAndOrderItemId(orderId, orderItemId))
            .thenReturn(Optional.empty());
        
        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> {
            orderItemService.deleteOrderItem(orderId, orderItemId);
        });
        
        verify(orderItemRepository, never()).delete(any());
    }
}
