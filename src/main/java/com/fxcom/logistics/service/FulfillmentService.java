package com.fxcom.logistics.service;

import com.fxcom.logistics.dto.FulfillmentCreateRequest;
import com.fxcom.logistics.dto.FulfillmentResponse;
import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.event.OrderEventPublisher;
import com.fxcom.logistics.exception.ResourceNotFoundException;
import com.fxcom.logistics.mapper.FulfillmentMapper;
import com.fxcom.logistics.model.Fulfillment;
import com.fxcom.logistics.model.Order;
import com.fxcom.logistics.repository.FulfillmentRepository;
import com.fxcom.logistics.repository.OrderRepository;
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
public class FulfillmentService {
    
    private final FulfillmentRepository fulfillmentRepository;
    private final OrderRepository orderRepository;
    private final FulfillmentMapper fulfillmentMapper;
    private final OrderEventPublisher eventPublisher;
    
    @Transactional
    public FulfillmentResponse createFulfillment(UUID orderId, FulfillmentCreateRequest request) {
        log.info("Creating fulfillment for order: {}", orderId);
        
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        
        // Check if fulfillment already exists (upsert logic)
        Fulfillment existingFulfillment = fulfillmentRepository
            .findByTenantTenantIdAndOrderOrderIdAndExternalFulfillmentId(
                order.getTenant().getTenantId(), orderId, request.getExternalFulfillmentId())
            .orElse(null);
        
        boolean isNewFulfillment = existingFulfillment == null;
        Fulfillment fulfillment;
        
        if (existingFulfillment != null) {
            log.info("Updating existing fulfillment: {}", existingFulfillment.getFulfillmentId());
            fulfillment = existingFulfillment;
            updateFulfillmentFields(fulfillment, request);
        } else {
            log.info("Creating new fulfillment");
            fulfillment = fulfillmentMapper.toEntity(request, Fulfillment.FulfillmentStatus.UNKNOWN);
            fulfillment.setTenant(order.getTenant());
            fulfillment.setOrder(order);
        }
        
        Fulfillment savedFulfillment = fulfillmentRepository.save(fulfillment);
        log.info("Fulfillment saved successfully: {}", savedFulfillment.getFulfillmentId());
        
        // Publish event for async processing (only for new fulfillments)
        if (isNewFulfillment) {
            eventPublisher.publishFulfillmentCreated(savedFulfillment);
        }
        
        return fulfillmentMapper.toResponse(savedFulfillment);
    }
    
    @Transactional(readOnly = true)
    public FulfillmentResponse getFulfillmentById(UUID orderId, UUID fulfillmentId) {
        log.info("Fetching fulfillment by id: {} for order: {}", fulfillmentId, orderId);
        Fulfillment fulfillment = fulfillmentRepository.findById(fulfillmentId)
            .orElseThrow(() -> new ResourceNotFoundException("Fulfillment not found with id: " + fulfillmentId));
        
        if (!fulfillment.getOrder().getOrderId().equals(orderId)) {
            throw new IllegalArgumentException("Fulfillment does not belong to the specified order");
        }
        
        return fulfillmentMapper.toResponse(fulfillment);
    }
    
    @Transactional(readOnly = true)
    public PagedResponse<FulfillmentResponse> listFulfillments(
        UUID orderId,
        Fulfillment.FulfillmentStatus status,
        String carrier,
        LocalDateTime from,
        LocalDateTime to,
        int page,
        int size,
        String sort
    ) {
        log.info("Listing fulfillments for order: {}", orderId);
        
        Sort sortObj = parseSort(sort);
        Pageable pageable = PageRequest.of(page, size, sortObj);
        
        Page<Fulfillment> fulfillmentPage = fulfillmentRepository.findByOrderIdWithFilters(
            orderId, status, carrier, from, to, pageable);
        
        List<FulfillmentResponse> responses = fulfillmentPage.getContent().stream()
            .map(fulfillmentMapper::toResponse)
            .collect(Collectors.toList());
        
        return PagedResponse.of(responses, page, size, fulfillmentPage.getTotalElements());
    }
    
    @Transactional(readOnly = true)
    public PagedResponse<FulfillmentResponse> searchFulfillmentsByExternal(
        UUID orderId,
        String externalFulfillmentId,
        int page,
        int size
    ) {
        log.info("Searching fulfillments by external ID for order: {}", orderId);
        
        Pageable pageable = PageRequest.of(page, size);
        Page<Fulfillment> fulfillmentPage = fulfillmentRepository.findByOrderIdAndExternalFulfillmentId(
            orderId, externalFulfillmentId, pageable);
        
        List<FulfillmentResponse> responses = fulfillmentPage.getContent().stream()
            .map(fulfillmentMapper::toResponse)
            .collect(Collectors.toList());
        
        return PagedResponse.of(responses, page, size, fulfillmentPage.getTotalElements());
    }
    
    @Transactional
    public void deleteFulfillment(UUID orderId, UUID fulfillmentId) {
        log.info("Deleting fulfillment: {} for order: {}", fulfillmentId, orderId);
        Fulfillment fulfillment = fulfillmentRepository.findById(fulfillmentId)
            .orElseThrow(() -> new ResourceNotFoundException("Fulfillment not found with id: " + fulfillmentId));
        
        if (!fulfillment.getOrder().getOrderId().equals(orderId)) {
            throw new IllegalArgumentException("Fulfillment does not belong to the specified order");
        }
        
        fulfillmentRepository.deleteById(fulfillmentId);
    }
    
    private void updateFulfillmentFields(Fulfillment fulfillment, FulfillmentCreateRequest request) {
        if (request.getStatus() != null) {
            fulfillment.setFulfillmentStatus(Fulfillment.FulfillmentStatus.valueOf(request.getStatus().name()));
        }
        if (request.getCarrier() != null) {
            fulfillment.setCarrier(request.getCarrier());
        }
        if (request.getServiceLevel() != null) {
            fulfillment.setServiceLevel(request.getServiceLevel());
        }
        if (request.getShippedAt() != null) {
            fulfillment.setShippedAt(request.getShippedAt());
        }
        if (request.getDeliveredAt() != null) {
            fulfillment.setDeliveredAt(request.getDeliveredAt());
        }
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
