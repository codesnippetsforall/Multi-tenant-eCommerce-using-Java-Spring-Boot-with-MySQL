package com.fxcom.logistics.service;

import com.fxcom.logistics.dto.OrderCreateRequest;
import com.fxcom.logistics.dto.OrderResponse;
import com.fxcom.logistics.dto.PagedResponse;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {
    
    private final OrderRepository orderRepository;
    private final TenantRepository tenantRepository;
    private final StoreRepository storeRepository;
    private final OrderMapper orderMapper;
    private final OrderEventPublisher eventPublisher;
    private final QueueService queueService;
    
    @Transactional
    public OrderResponse createOrUpdateOrder(OrderCreateRequest request) {
        log.info("Creating/updating order with externalOrderId: {} for tenant: {}", 
            request.getExternalOrderId(), request.getOrgId());
        
        // Validate tenant exists
        Tenant tenant = tenantRepository.findById(request.getOrgId())
            .orElseThrow(() -> new ResourceNotFoundException("Tenant not found with id: " + request.getOrgId()));
        
        // Validate store exists and belongs to tenant
        Store store = storeRepository.findById(request.getWebsiteId())
            .orElseThrow(() -> new ResourceNotFoundException("Store not found with id: " + request.getWebsiteId()));
        
        if (!store.getTenant().getTenantId().equals(request.getOrgId())) {
            throw new IllegalArgumentException("Store does not belong to the specified tenant");
        }
        
        // Check if order already exists (upsert logic)
        Order existingOrder = orderRepository
            .findByTenantTenantIdAndStoreStoreIdAndExternalOrderId(
                request.getOrgId(), request.getWebsiteId(), request.getExternalOrderId())
            .orElse(null);
        
        boolean isNewOrder = existingOrder == null;
        Order order;
        
        if (existingOrder != null) {
            // Update existing order
            log.info("Updating existing order: {}", existingOrder.getOrderId());
            order = existingOrder;
            updateOrderFields(order, request);
        } else {
            // Create new order
            log.info("Creating new order");
            order = orderMapper.toEntity(request, 
                Order.OrderStatus.CREATED,
                Order.FinancialStatus.UNKNOWN,
                Order.FulfillmentOverallStatus.UNKNOWN);
            order.setTenant(tenant);
            order.setStore(store);
            order.setIngestedAt(LocalDateTime.now());
        }
        
        Order savedOrder = orderRepository.save(order);
        log.info("Order saved successfully: {}", savedOrder.getOrderId());
        
        OrderResponse response = orderMapper.toResponse(savedOrder);
        
        // Publish Spring event for internal async processing
        if (isNewOrder) {
            eventPublisher.publishOrderCreated(savedOrder);
        }
        
        // Send message to queue for external systems
        Map<String, Object> orderData = buildOrderPayload(savedOrder, response);
        if (isNewOrder) {
            queueService.sendOrderCreatedEvent(
                savedOrder.getTenant().getTenantId(),
                savedOrder.getStore().getStoreId(),
                savedOrder.getOrderId(),
                savedOrder.getExternalOrderId(),
                orderData
            );
        } else {
            queueService.sendOrderUpdatedEvent(
                savedOrder.getTenant().getTenantId(),
                savedOrder.getStore().getStoreId(),
                savedOrder.getOrderId(),
                savedOrder.getExternalOrderId(),
                orderData
            );
        }
        
        return response;
    }
    
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(UUID orderId) {
        log.info("Fetching order by id: {}", orderId);
        
        // Log for debugging
        log.debug("Looking for order with UUID: {}", orderId);
        log.debug("Total orders in DB: {}", orderRepository.count());
        
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> {
                log.error("Order not found with id: {}. Total orders in database: {}", 
                    orderId, orderRepository.count());
                return new ResourceNotFoundException("Order not found with id: " + orderId);
            });
        
        log.debug("Order found: {}", order.getExternalOrderId());
        return orderMapper.toResponse(order);
    }
    
    @Transactional(readOnly = true)
    public PagedResponse<OrderResponse> searchOrders(
        UUID tenantId,
        UUID storeId,
        Order.OrderStatus status,
        Order.FinancialStatus financialStatus,
        Order.FulfillmentOverallStatus fulfillmentStatus,
        LocalDateTime from,
        LocalDateTime to,
        int page,
        int size,
        String sort
    ) {
        log.info("Searching orders for tenant: {}, store: {}", tenantId, storeId);
        
        Sort sortObj = parseSort(sort);
        Pageable pageable = PageRequest.of(page, size, sortObj);
        
        Page<Order> orderPage = orderRepository.searchOrders(
            tenantId, storeId, status, financialStatus, fulfillmentStatus, from, to, pageable);
        
        List<OrderResponse> responses = orderPage.getContent().stream()
            .map(orderMapper::toResponse)
            .collect(Collectors.toList());
        
        return PagedResponse.of(responses, page, size, orderPage.getTotalElements());
    }
    
    @Transactional(readOnly = true)
    public PagedResponse<OrderResponse> searchOrdersByExternal(
        UUID tenantId,
        UUID storeId,
        String externalOrderId,
        String externalOrderNumber,
        int page,
        int size
    ) {
        log.info("Searching orders by external ID for tenant: {}", tenantId);
        
        Pageable pageable = PageRequest.of(page, size);
        // If both are null but one might be provided as identifier, use it for both fields
        String identifier = (externalOrderId != null && !externalOrderId.isEmpty()) ? externalOrderId : 
                           (externalOrderNumber != null && !externalOrderNumber.isEmpty()) ? externalOrderNumber : null;
        
        Page<Order> orderPage = orderRepository.searchByExternal(
            tenantId, storeId, externalOrderId, externalOrderNumber, identifier, pageable);
        
        List<OrderResponse> responses = orderPage.getContent().stream()
            .map(orderMapper::toResponse)
            .collect(Collectors.toList());
        
        return PagedResponse.of(responses, page, size, orderPage.getTotalElements());
    }
    
    @Transactional(readOnly = true)
    public OrderResponse getOrderByExternalIdentifier(UUID tenantId, UUID storeId, String identifier) {
        log.info("Fetching order by external identifier: {} for tenant: {}", identifier, tenantId);
        
        Pageable pageable = PageRequest.of(0, 1);
        Page<Order> orderPage = orderRepository.searchByExternal(
            tenantId, storeId, null, null, identifier, pageable);
        
        if (orderPage.getContent().isEmpty()) {
            throw new ResourceNotFoundException("Order not found with external identifier: " + identifier);
        }
        
        return orderMapper.toResponse(orderPage.getContent().get(0));
    }
    
    @Transactional
    public void deleteOrder(UUID orderId) {
        log.info("Deleting order: {}", orderId);
        if (!orderRepository.existsById(orderId)) {
            throw new ResourceNotFoundException("Order not found with id: " + orderId);
        }
        orderRepository.deleteById(orderId);
    }
    
    private void updateOrderFields(Order order, OrderCreateRequest request) {
        if (request.getExternalOrderNumber() != null) {
            order.setExternalOrderNumber(request.getExternalOrderNumber());
        }
        if (request.getStatus() != null) {
            order.setOrderStatus(Order.OrderStatus.valueOf(request.getStatus().name()));
        }
        if (request.getFinancialStatus() != null) {
            order.setFinancialStatus(Order.FinancialStatus.valueOf(request.getFinancialStatus().name()));
        }
        if (request.getFulfillmentStatus() != null) {
            order.setFulfillmentStatus(Order.FulfillmentOverallStatus.valueOf(request.getFulfillmentStatus().name()));
        }
        if (request.getCustomerEmail() != null) {
            order.setCustomerEmail(request.getCustomerEmail());
        }
        if (request.getOrderTotal() != null) {
            order.setOrderTotalAmount(request.getOrderTotal());
        }
        if (request.getCurrency() != null) {
            order.setCurrency(request.getCurrency());
        }
        if (request.getOrderCreatedAt() != null && order.getOrderCreatedAt() == null) {
            order.setOrderCreatedAt(request.getOrderCreatedAt());
        }
        if (request.getOrderUpdatedAt() != null) {
            order.setOrderUpdatedAt(request.getOrderUpdatedAt());
        }
    }
    
    private Sort parseSort(String sort) {
        if (sort == null || sort.isEmpty()) {
            return Sort.by(Sort.Direction.DESC, "orderUpdatedAt");
        }
        
        String[] parts = sort.split(",");
        String field = parts[0];
        Sort.Direction direction = parts.length > 1 && "asc".equalsIgnoreCase(parts[1]) 
            ? Sort.Direction.ASC : Sort.Direction.DESC;
        
        return Sort.by(direction, field);
    }
    
    /**
     * Build order payload for queue message
     * Converts all values to JSON-serializable types (String, Number, Boolean, null)
     */
    private Map<String, Object> buildOrderPayload(Order order, OrderResponse response) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderId", order.getOrderId() != null ? order.getOrderId().toString() : null);
        payload.put("externalOrderId", order.getExternalOrderId());
        payload.put("externalOrderNumber", order.getExternalOrderNumber());
        payload.put("status", order.getOrderStatus() != null ? order.getOrderStatus().name() : null);
        payload.put("financialStatus", order.getFinancialStatus() != null ? order.getFinancialStatus().name() : null);
        payload.put("fulfillmentStatus", order.getFulfillmentStatus() != null ? order.getFulfillmentStatus().name() : null);
        payload.put("orderTotal", order.getOrderTotalAmount());
        payload.put("currency", order.getCurrency());
        payload.put("customerEmail", order.getCustomerEmail());
        // Convert LocalDateTime to String for JSON serialization
        payload.put("orderCreatedAt", order.getOrderCreatedAt() != null ? order.getOrderCreatedAt().toString() : null);
        payload.put("orderUpdatedAt", order.getOrderUpdatedAt() != null ? order.getOrderUpdatedAt().toString() : null);
        payload.put("ingestedAt", order.getIngestedAt() != null ? order.getIngestedAt().toString() : null);
        return payload;
    }
}
