package com.fxcom.logistics.controller;

import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.dto.StoreCreateRequest;
import com.fxcom.logistics.dto.StorePatchRequest;
import com.fxcom.logistics.dto.StoreResponse;
import com.fxcom.logistics.dto.StoreUpdateRequest;
import com.fxcom.logistics.model.Store;
import com.fxcom.logistics.service.StoreService;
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
@RequestMapping("/organizations/{orgId}/websites")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Websites", description = "Website (Store) management APIs")
public class StoreController {
    
    private final StoreService storeService;
    
    @PostMapping
    @Operation(
        summary = "Create Store",
        description = "Create a new store/website for an organization. Returns the created store with generated ID."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Store created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "Organization not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<StoreResponse> createStore(
        @Parameter(description = "Organization ID") @PathVariable UUID orgId,
        @Valid @RequestBody StoreCreateRequest request) {
        log.info("POST /organizations/{}/websites - Creating store", orgId);
        StoreResponse response = storeService.createStore(orgId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    @GetMapping
    @Operation(
        summary = "Get All Stores / Search Stores",
        description = "Get all stores/websites for an organization with pagination. Supports filtering by status, platform, code, domain, and date range. Use query parameters: status, platform, code, domain, from, to, page, size, sort."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "List of stores returned successfully"),
        @ApiResponse(responseCode = "404", description = "Organization not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<PagedResponse<StoreResponse>> listStores(
        @Parameter(description = "Organization ID") @PathVariable UUID orgId,
        @Parameter(description = "Status") @RequestParam(required = false) Store.StoreStatus status,
        @Parameter(description = "Platform") @RequestParam(required = false) Store.Platform platform,
        @Parameter(description = "Code") @RequestParam(required = false) String code,
        @Parameter(description = "Domain") @RequestParam(required = false) String domain,
        @Parameter(description = "Start datetime (ISO-8601)") @RequestParam(required = false) 
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
        @Parameter(description = "End datetime (ISO-8601)") @RequestParam(required = false) 
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
        @Parameter(description = "Page index (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "50") int size,
        @Parameter(description = "Sort (field,direction)") @RequestParam(required = false, defaultValue = "updatedAt,desc") String sort) {
        log.info("GET /organizations/{}/websites - Listing stores", orgId);
        PagedResponse<StoreResponse> response = storeService.searchStores(
            orgId, status, platform, code, domain, from, to, page, size, sort);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/search")
    @Operation(
        summary = "Search Stores by Code/Domain",
        description = "Search stores by code or domain within an organization. Use query parameters: code, domain, websiteId (optional), page, size."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Search results returned successfully"),
        @ApiResponse(responseCode = "404", description = "Organization not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<PagedResponse<StoreResponse>> searchStores(
        @Parameter(description = "Organization ID") @PathVariable UUID orgId,
        @Parameter(description = "Website UUID") @RequestParam(required = false) UUID websiteId,
        @Parameter(description = "Code") @RequestParam(required = false) String code,
        @Parameter(description = "Domain") @RequestParam(required = false) String domain,
        @Parameter(description = "Page index (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "50") int size) {
        log.info("GET /organizations/{}/websites/search - Searching stores", orgId);
        PagedResponse<StoreResponse> response = storeService.searchStoresByCodeOrDomain(
            orgId, websiteId, code, domain, page, size);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/{websiteId}")
    @Operation(
        summary = "Get Store by ID",
        description = "Get a specific store/website by ID for a given organization. Returns complete store details."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Store found"),
        @ApiResponse(responseCode = "404", description = "Store not found or doesn't belong to organization"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<StoreResponse> getStoreById(
        @Parameter(description = "Organization ID") @PathVariable UUID orgId,
        @Parameter(description = "Website ID") @PathVariable UUID websiteId) {
        log.info("GET /organizations/{}/websites/{}", orgId, websiteId);
        StoreResponse response = storeService.getStoreById(orgId, websiteId);
        return ResponseEntity.ok(response);
    }
    
    @PutMapping("/{websiteId}")
    @Operation(
        summary = "Update Store (Full)",
        description = "Update store with full replace - all fields are required. Replaces entire store object."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Store updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "Store not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<StoreResponse> updateStore(
        @Parameter(description = "Organization ID") @PathVariable UUID orgId,
        @Parameter(description = "Website ID") @PathVariable UUID websiteId,
        @Valid @RequestBody StoreUpdateRequest request) {
        log.info("PUT /organizations/{}/websites/{} - Updating store", orgId, websiteId);
        StoreResponse response = storeService.updateStore(orgId, websiteId, request);
        return ResponseEntity.ok(response);
    }
    
    @PatchMapping("/{websiteId}")
    @Operation(
        summary = "Update Store (Partial)",
        description = "Update store partially - only provided fields will be updated. Other fields remain unchanged."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Store updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "Store not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<StoreResponse> patchStore(
        @Parameter(description = "Organization ID") @PathVariable UUID orgId,
        @Parameter(description = "Website ID") @PathVariable UUID websiteId,
        @Valid @RequestBody StorePatchRequest request) {
        log.info("PATCH /organizations/{}/websites/{} - Patching store", orgId, websiteId);
        StoreResponse response = storeService.patchStore(orgId, websiteId, request);
        return ResponseEntity.ok(response);
    }
    
    @DeleteMapping("/{websiteId}")
    @Operation(
        summary = "Delete Store",
        description = "Delete a store/website by ID for a given organization. Returns 204 No Content on success."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Store deleted successfully"),
        @ApiResponse(responseCode = "404", description = "Store not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<Void> deleteStore(
        @Parameter(description = "Organization ID") @PathVariable UUID orgId,
        @Parameter(description = "Website ID") @PathVariable UUID websiteId) {
        log.info("DELETE /organizations/{}/websites/{}", orgId, websiteId);
        storeService.deleteStore(orgId, websiteId);
        return ResponseEntity.noContent().build();
    }
}
