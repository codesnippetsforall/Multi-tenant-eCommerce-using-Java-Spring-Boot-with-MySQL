package com.fxcom.logistics.controller;

import com.fxcom.logistics.dto.OrderItemCreateRequest;
import com.fxcom.logistics.dto.OrderItemPatchRequest;
import com.fxcom.logistics.dto.OrderItemResponse;
import com.fxcom.logistics.dto.OrderItemUpdateRequest;
import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.service.OrderItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/orders/{orderId}/items")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Order Items", description = "Order Item management APIs")
public class OrderItemController {
    
    private final OrderItemService orderItemService;
    
    @PostMapping
    @Operation(
        summary = "Create Order Item",
        description = "Create a new order item for an order. If order item with same externalLineItemId exists, it will be updated (upsert). Returns created/updated order item with generated ID."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Order item created/updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "Order not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<OrderItemResponse> createOrderItem(
        @Parameter(description = "Order ID") @PathVariable UUID orderId,
        @Valid @RequestBody OrderItemCreateRequest request) {
        log.info("POST /orders/{}/items - Creating order item", orderId);
        OrderItemResponse response = orderItemService.createOrderItem(orderId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    @GetMapping("/{orderItemId}")
    @Operation(
        summary = "Get Order Item by ID",
        description = "Get a specific order item by its ID for a given order. Returns complete order item details."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Order item found"),
        @ApiResponse(responseCode = "404", description = "Order item not found or doesn't belong to order"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<OrderItemResponse> getOrderItemById(
        @Parameter(description = "Order ID") @PathVariable UUID orderId,
        @Parameter(description = "Order Item ID") @PathVariable UUID orderItemId) {
        log.info("GET /orders/{}/items/{}", orderId, orderItemId);
        OrderItemResponse response = orderItemService.getOrderItemById(orderId, orderItemId);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping
    @Operation(
        summary = "Get All Order Items / List Order Items",
        description = "Get all order items for an order with pagination. Supports filtering by SKU and externalLineItemId. Use query parameters: sku, externalLineItemId, page, size, sort."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "List of order items returned successfully"),
        @ApiResponse(responseCode = "404", description = "Order not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<PagedResponse<OrderItemResponse>> listOrderItems(
        @Parameter(description = "Order ID") @PathVariable UUID orderId,
        @Parameter(description = "SKU") @RequestParam(required = false) String sku,
        @Parameter(description = "External Line Item ID") @RequestParam(required = false) String externalLineItemId,
        @Parameter(description = "Page index (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "50") int size,
        @Parameter(description = "Sort (field,direction)") @RequestParam(required = false, defaultValue = "updatedAt,desc") String sort) {
        log.info("GET /orders/{}/items - Listing order items", orderId);
        PagedResponse<OrderItemResponse> response = orderItemService.listOrderItems(
            orderId, sku, externalLineItemId, page, size, sort);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/search")
    @Operation(
        summary = "Search Order Items by External Line Item ID",
        description = "Search order items by external line item ID for a given order. Returns paginated results."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Search results returned successfully"),
        @ApiResponse(responseCode = "400", description = "Missing required externalLineItemId parameter"),
        @ApiResponse(responseCode = "404", description = "Order not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<PagedResponse<OrderItemResponse>> searchOrderItemsByExternal(
        @Parameter(description = "Order ID") @PathVariable UUID orderId,
        @Parameter(description = "External Line Item ID", required = true) @RequestParam String externalLineItemId,
        @Parameter(description = "Page index (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "50") int size) {
        log.info("GET /orders/{}/items/search - Searching by external line item ID", orderId);
        PagedResponse<OrderItemResponse> response = orderItemService.searchOrderItemsByExternal(
            orderId, externalLineItemId, page, size);
        return ResponseEntity.ok(response);
    }
    
    @PutMapping("/{orderItemId}")
    @Operation(
        summary = "Update Order Item (Full)",
        description = "Update order item with full replace - all fields are required. Replaces entire order item object."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Order item updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "Order item not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<OrderItemResponse> updateOrderItem(
        @Parameter(description = "Order ID") @PathVariable UUID orderId,
        @Parameter(description = "Order Item ID") @PathVariable UUID orderItemId,
        @Valid @RequestBody OrderItemUpdateRequest request) {
        log.info("PUT /orders/{}/items/{} - Updating order item", orderId, orderItemId);
        OrderItemResponse response = orderItemService.updateOrderItem(orderId, orderItemId, request);
        return ResponseEntity.ok(response);
    }
    
    @PatchMapping("/{orderItemId}")
    @Operation(
        summary = "Update Order Item (Partial)",
        description = "Update order item partially - only provided fields will be updated. Other fields remain unchanged."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Order item updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "Order item not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<OrderItemResponse> patchOrderItem(
        @Parameter(description = "Order ID") @PathVariable UUID orderId,
        @Parameter(description = "Order Item ID") @PathVariable UUID orderItemId,
        @Valid @RequestBody OrderItemPatchRequest request) {
        log.info("PATCH /orders/{}/items/{} - Patching order item", orderId, orderItemId);
        OrderItemResponse response = orderItemService.patchOrderItem(orderId, orderItemId, request);
        return ResponseEntity.ok(response);
    }
    
    @DeleteMapping("/{orderItemId}")
    @Operation(
        summary = "Delete Order Item",
        description = "Delete an order item by ID for a given order. Returns 204 No Content on success."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Order item deleted successfully"),
        @ApiResponse(responseCode = "404", description = "Order item not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<Void> deleteOrderItem(
        @Parameter(description = "Order ID") @PathVariable UUID orderId,
        @Parameter(description = "Order Item ID") @PathVariable UUID orderItemId) {
        log.info("DELETE /orders/{}/items/{}", orderId, orderItemId);
        orderItemService.deleteOrderItem(orderId, orderItemId);
        return ResponseEntity.noContent().build();
    }
}
