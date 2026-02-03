package com.fxcom.logistics.controller;

import com.fxcom.logistics.dto.OrderCreateRequest;
import com.fxcom.logistics.dto.OrderResponse;
import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.model.Order;
import com.fxcom.logistics.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Orders", description = "Order management APIs")
public class OrderController {
    
    private final OrderService orderService;
    
    @PostMapping
    @Operation(
        summary = "Create Order",
        description = "Create a new order or update existing order (upsert based on externalOrderId). If order with same externalOrderId exists, it will be updated. Returns created/updated order with generated ID."
    )
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody OrderCreateRequest request) {
        log.info("POST /orders - Creating/updating order");
        OrderResponse response = orderService.createOrUpdateOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    @GetMapping("/{orderId}")
    @Operation(
        summary = "Get Order by ID",
        description = "Retrieve a specific order by its UUID. Alternatively, can use external order ID/number with orgId parameter. Returns complete order details."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Order found"),
        @ApiResponse(responseCode = "400", description = "Invalid order ID format or missing orgId for external ID"),
        @ApiResponse(responseCode = "404", description = "Order not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<OrderResponse> getOrderById(
        @Parameter(description = "Order ID (UUID) or External Order ID/Number") @PathVariable String orderId,
        @Parameter(description = "Organization ID (required if using external identifier)") @RequestParam(required = false) UUID orgId,
        @Parameter(description = "Website/Store ID (optional if using external identifier)") @RequestParam(required = false) UUID websiteId) {
        log.info("GET /orders/{}", orderId);
        
        // Try to parse as UUID first
        try {
            UUID uuid = UUID.fromString(orderId);
            OrderResponse response = orderService.getOrderById(uuid);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            // Not a UUID, treat as external identifier
            if (orgId == null) {
                return ResponseEntity.badRequest().build();
            }
            OrderResponse response = orderService.getOrderByExternalIdentifier(orgId, websiteId, orderId);
            return ResponseEntity.ok(response);
        }
    }
    
    @GetMapping
    @Operation(
        summary = "Get All Orders / Search Orders",
        description = "Get all orders for an organization with pagination. Supports filtering by status, financialStatus, fulfillmentStatus, websiteId, and date range (from/to). Use query parameters: orgId (required), websiteId, status, financialStatus, fulfillmentStatus, from, to, page, size, sort."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "List of orders returned successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid query parameters"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<PagedResponse<OrderResponse>> searchOrders(
        @Parameter(description = "Organization ID", required = true) @RequestParam UUID orgId,
        @Parameter(description = "Website/Store ID") @RequestParam(required = false) UUID websiteId,
        @Parameter(description = "Order status") @RequestParam(required = false) Order.OrderStatus status,
        @Parameter(description = "Financial status") @RequestParam(required = false) Order.FinancialStatus financialStatus,
        @Parameter(description = "Fulfillment status") @RequestParam(required = false) Order.FulfillmentOverallStatus fulfillmentStatus,
        @Parameter(description = "Start datetime (ISO-8601)") @RequestParam(required = false) 
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
        @Parameter(description = "End datetime (ISO-8601)") @RequestParam(required = false) 
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
        @Parameter(description = "Page index (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "50") int size,
        @Parameter(description = "Sort (field,direction)") @RequestParam(required = false, defaultValue = "orderUpdatedAt,desc") String sort) {
        log.info("GET /orders - Searching orders for orgId: {}", orgId);
        PagedResponse<OrderResponse> response = orderService.searchOrders(
            orgId, websiteId, status, financialStatus, fulfillmentStatus, from, to, page, size, sort);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/search")
    @Operation(summary = "Search order by external order id/number")
    public ResponseEntity<PagedResponse<OrderResponse>> searchOrdersByExternal(
        @Parameter(description = "Organization ID", required = true) @RequestParam UUID orgId,
        @Parameter(description = "Website/Store ID") @RequestParam(required = false) UUID websiteId,
        @Parameter(description = "External Order ID") @RequestParam(required = false) String externalOrderId,
        @Parameter(description = "External Order Number") @RequestParam(required = false) String externalOrderNumber,
        @Parameter(description = "Page index (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "50") int size) {
        log.info("GET /orders/search - Searching by external ID");
        PagedResponse<OrderResponse> response = orderService.searchOrdersByExternal(
            orgId, websiteId, externalOrderId, externalOrderNumber, page, size);
        return ResponseEntity.ok(response);
    }
    
    @DeleteMapping("/{orderId}")
    @Operation(
        summary = "Delete Order",
        description = "Delete an order by ID. Returns 204 No Content on success."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Order deleted successfully"),
        @ApiResponse(responseCode = "404", description = "Order not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<Void> deleteOrder(
        @Parameter(description = "Order ID") @PathVariable UUID orderId) {
        log.info("DELETE /orders/{}", orderId);
        orderService.deleteOrder(orderId);
        return ResponseEntity.noContent().build();
    }
}
