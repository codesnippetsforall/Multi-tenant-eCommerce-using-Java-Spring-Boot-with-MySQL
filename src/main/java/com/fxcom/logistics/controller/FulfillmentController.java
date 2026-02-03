package com.fxcom.logistics.controller;

import com.fxcom.logistics.dto.FulfillmentCreateRequest;
import com.fxcom.logistics.dto.FulfillmentResponse;
import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.model.Fulfillment;
import com.fxcom.logistics.service.FulfillmentService;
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
@RequestMapping("/orders/{orderId}/fulfillments")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Fulfillments", description = "Fulfillment management APIs")
public class FulfillmentController {
    
    private final FulfillmentService fulfillmentService;
    
    @PostMapping
    @Operation(
        summary = "Create Fulfillment",
        description = "Create a fulfillment for an order. If fulfillment with same externalFulfillmentId exists, it will be updated (upsert). Returns created/updated fulfillment with generated ID."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Fulfillment created/updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "Order not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<FulfillmentResponse> createFulfillment(
        @Parameter(description = "Order ID") @PathVariable UUID orderId,
        @Valid @RequestBody FulfillmentCreateRequest request) {
        log.info("POST /orders/{}/fulfillments - Creating fulfillment", orderId);
        FulfillmentResponse response = fulfillmentService.createFulfillment(orderId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    @GetMapping("/{fulfillmentId}")
    @Operation(
        summary = "Get Fulfillment by ID",
        description = "Get a specific fulfillment by its ID for a given order. Returns complete fulfillment details."
    )
    public ResponseEntity<FulfillmentResponse> getFulfillmentById(
        @Parameter(description = "Order ID") @PathVariable UUID orderId,
        @Parameter(description = "Fulfillment ID") @PathVariable UUID fulfillmentId) {
        log.info("GET /orders/{}/fulfillments/{}", orderId, fulfillmentId);
        FulfillmentResponse response = fulfillmentService.getFulfillmentById(orderId, fulfillmentId);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping
    @Operation(
        summary = "Get All Fulfillments / List Fulfillments",
        description = "Get all fulfillments for an order with pagination. Supports filtering by status, carrier, and date range (from/to). Use query parameters: status, carrier, from, to, page, size, sort."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "List of fulfillments returned successfully"),
        @ApiResponse(responseCode = "404", description = "Order not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<PagedResponse<FulfillmentResponse>> listFulfillments(
        @Parameter(description = "Order ID") @PathVariable UUID orderId,
        @Parameter(description = "Fulfillment status") @RequestParam(required = false) Fulfillment.FulfillmentStatus status,
        @Parameter(description = "Carrier") @RequestParam(required = false) String carrier,
        @Parameter(description = "Start datetime (ISO-8601)") @RequestParam(required = false) 
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
        @Parameter(description = "End datetime (ISO-8601)") @RequestParam(required = false) 
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
        @Parameter(description = "Page index (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "50") int size,
        @Parameter(description = "Sort (field,direction)") @RequestParam(required = false, defaultValue = "updatedAt,desc") String sort) {
        log.info("GET /orders/{}/fulfillments - Listing fulfillments", orderId);
        PagedResponse<FulfillmentResponse> response = fulfillmentService.listFulfillments(
            orderId, status, carrier, from, to, page, size, sort);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/search")
    @Operation(summary = "Search fulfillment by external fulfillment id")
    public ResponseEntity<PagedResponse<FulfillmentResponse>> searchFulfillmentsByExternal(
        @Parameter(description = "Order ID") @PathVariable UUID orderId,
        @Parameter(description = "External Fulfillment ID", required = true) @RequestParam String externalFulfillmentId,
        @Parameter(description = "Page index (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "50") int size) {
        log.info("GET /orders/{}/fulfillments/search - Searching by external ID", orderId);
        PagedResponse<FulfillmentResponse> response = fulfillmentService.searchFulfillmentsByExternal(
            orderId, externalFulfillmentId, page, size);
        return ResponseEntity.ok(response);
    }
    
    @DeleteMapping("/{fulfillmentId}")
    @Operation(
        summary = "Delete Fulfillment",
        description = "Delete a fulfillment by ID for a given order. Returns 204 No Content on success."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Fulfillment deleted successfully"),
        @ApiResponse(responseCode = "404", description = "Fulfillment not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<Void> deleteFulfillment(
        @Parameter(description = "Order ID") @PathVariable UUID orderId,
        @Parameter(description = "Fulfillment ID") @PathVariable UUID fulfillmentId) {
        log.info("DELETE /orders/{}/fulfillments/{}", orderId, fulfillmentId);
        fulfillmentService.deleteFulfillment(orderId, fulfillmentId);
        return ResponseEntity.noContent().build();
    }
}
