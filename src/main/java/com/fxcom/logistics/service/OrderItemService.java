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
import com.fxcom.logistics.repository.OrderItemRepository;
import com.fxcom.logistics.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderItemService {
    
    private final OrderItemRepository orderItemRepository;
    private final OrderRepository orderRepository;
    private final OrderItemMapper orderItemMapper;
    
    @Transactional
    public OrderItemResponse createOrderItem(UUID orderId, OrderItemCreateRequest request) {
        log.info("Creating order item for order: {}", orderId);
        
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("order.not.found", new Object[]{orderId}));
        
        // Check if order item already exists (upsert logic)
        OrderItem existingOrderItem = orderItemRepository
            .findByTenantTenantIdAndOrderOrderIdAndExternalLineItemId(
                order.getTenant().getTenantId(), orderId, request.getExternalLineItemId())
            .orElse(null);
        
        OrderItem orderItem;
        
        if (existingOrderItem != null) {
            log.info("Updating existing order item: {}", existingOrderItem.getOrderItemId());
            orderItem = existingOrderItem;
            orderItemMapper.updateEntity(orderItem, 
                OrderItemUpdateRequest.builder()
                    .externalLineItemId(request.getExternalLineItemId())
                    .sku(request.getSku())
                    .title(request.getTitle())
                    .quantityOrdered(request.getQuantityOrdered())
                    .unitPrice(request.getUnitPrice())
                    .build());
        } else {
            log.info("Creating new order item");
            orderItem = orderItemMapper.toEntity(request);
            orderItem.setTenant(order.getTenant());
            orderItem.setOrder(order);
        }
        
        OrderItem savedOrderItem = orderItemRepository.save(orderItem);
        log.info("Order item saved successfully: {}", savedOrderItem.getOrderItemId());
        
        return orderItemMapper.toResponse(savedOrderItem);
    }
    
    @Transactional(readOnly = true)
    public OrderItemResponse getOrderItemById(UUID orderId, UUID orderItemId) {
        log.info("Fetching order item by id: {} for order: {}", orderItemId, orderId);
        OrderItem orderItem = orderItemRepository.findByOrderOrderIdAndOrderItemId(orderId, orderItemId)
            .orElseThrow(() -> new ResourceNotFoundException("order.item.not.found", new Object[]{orderItemId}));
        
        // Verify order item belongs to the specified order
        if (!orderItem.getOrder().getOrderId().equals(orderId)) {
            throw new ResourceNotFoundException("order.item.not.found", new Object[]{orderItemId});
        }
        
        return orderItemMapper.toResponse(orderItem);
    }
    
    @Transactional(readOnly = true)
    public PagedResponse<OrderItemResponse> listOrderItems(
            UUID orderId, String sku, String externalLineItemId,
            int page, int size, String sort) {
        log.info("Listing order items for order: {}", orderId);
        
        // Verify order exists
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("order.not.found", new Object[]{orderId}));
        
        // Parse sort parameter
        Sort sortObj = parseSort(sort, "updatedAt,desc");
        Pageable pageable = PageRequest.of(page, size, sortObj);
        
        Page<OrderItem> orderItemPage = orderItemRepository.searchOrderItems(
            order.getTenant().getTenantId(), orderId, sku, externalLineItemId, pageable);
        
        List<OrderItemResponse> responses = orderItemPage.getContent().stream()
            .map(orderItemMapper::toResponse)
            .collect(Collectors.toList());
        
        return PagedResponse.<OrderItemResponse>builder()
            .data(responses)
            .page(orderItemPage.getNumber())
            .size(orderItemPage.getSize())
            .totalElements(orderItemPage.getTotalElements())
            .totalPages(orderItemPage.getTotalPages())
            .hasNext(orderItemPage.hasNext())
            .build();
    }
    
    @Transactional(readOnly = true)
    public PagedResponse<OrderItemResponse> searchOrderItemsByExternal(
            UUID orderId, String externalLineItemId, int page, int size) {
        log.info("Searching order items by external line item ID: {} for order: {}", externalLineItemId, orderId);
        
        // Verify order exists
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("order.not.found", new Object[]{orderId}));
        
        Pageable pageable = PageRequest.of(page, size);
        
        Page<OrderItem> orderItemPage = orderItemRepository.searchOrderItems(
            order.getTenant().getTenantId(), orderId, null, externalLineItemId, pageable);
        
        List<OrderItemResponse> responses = orderItemPage.getContent().stream()
            .map(orderItemMapper::toResponse)
            .collect(Collectors.toList());
        
        return PagedResponse.<OrderItemResponse>builder()
            .data(responses)
            .page(orderItemPage.getNumber())
            .size(orderItemPage.getSize())
            .totalElements(orderItemPage.getTotalElements())
            .totalPages(orderItemPage.getTotalPages())
            .hasNext(orderItemPage.hasNext())
            .build();
    }
    
    @Transactional
    public OrderItemResponse updateOrderItem(UUID orderId, UUID orderItemId, OrderItemUpdateRequest request) {
        log.info("Updating order item: {} for order: {}", orderItemId, orderId);
        
        OrderItem orderItem = orderItemRepository.findByOrderOrderIdAndOrderItemId(orderId, orderItemId)
            .orElseThrow(() -> new ResourceNotFoundException("order.item.not.found", new Object[]{orderItemId}));
        
        // Verify order item belongs to the specified order
        if (!orderItem.getOrder().getOrderId().equals(orderId)) {
            throw new ResourceNotFoundException("order.item.not.found", new Object[]{orderItemId});
        }
        
        orderItemMapper.updateEntity(orderItem, request);
        OrderItem savedOrderItem = orderItemRepository.save(orderItem);
        log.info("Order item updated successfully: {}", savedOrderItem.getOrderItemId());
        
        return orderItemMapper.toResponse(savedOrderItem);
    }
    
    @Transactional
    public OrderItemResponse patchOrderItem(UUID orderId, UUID orderItemId, OrderItemPatchRequest request) {
        log.info("Patching order item: {} for order: {}", orderItemId, orderId);
        
        OrderItem orderItem = orderItemRepository.findByOrderOrderIdAndOrderItemId(orderId, orderItemId)
            .orElseThrow(() -> new ResourceNotFoundException("order.item.not.found", new Object[]{orderItemId}));
        
        // Verify order item belongs to the specified order
        if (!orderItem.getOrder().getOrderId().equals(orderId)) {
            throw new ResourceNotFoundException("order.item.not.found", new Object[]{orderItemId});
        }
        
        orderItemMapper.patchEntity(orderItem, request);
        OrderItem savedOrderItem = orderItemRepository.save(orderItem);
        log.info("Order item patched successfully: {}", savedOrderItem.getOrderItemId());
        
        return orderItemMapper.toResponse(savedOrderItem);
    }
    
    @Transactional
    public void deleteOrderItem(UUID orderId, UUID orderItemId) {
        log.info("Deleting order item: {} for order: {}", orderItemId, orderId);
        
        OrderItem orderItem = orderItemRepository.findByOrderOrderIdAndOrderItemId(orderId, orderItemId)
            .orElseThrow(() -> new ResourceNotFoundException("order.item.not.found", new Object[]{orderItemId}));
        
        // Verify order item belongs to the specified order
        if (!orderItem.getOrder().getOrderId().equals(orderId)) {
            throw new ResourceNotFoundException("order.item.not.found", new Object[]{orderItemId});
        }
        
        orderItemRepository.delete(orderItem);
        log.info("Order item deleted successfully: {}", orderItemId);
    }
    
    private Sort parseSort(String sortParam, String defaultSort) {
        if (sortParam == null || sortParam.trim().isEmpty()) {
            sortParam = defaultSort;
        }
        
        String[] parts = sortParam.split(",");
        String field = parts[0].trim();
        Sort.Direction direction = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim()) 
            ? Sort.Direction.DESC 
            : Sort.Direction.ASC;
        
        return Sort.by(direction, field);
    }
}
