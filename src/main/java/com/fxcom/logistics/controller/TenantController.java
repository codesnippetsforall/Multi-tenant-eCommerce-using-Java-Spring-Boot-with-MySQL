package com.fxcom.logistics.controller;

import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.dto.TenantCreateRequest;
import com.fxcom.logistics.dto.TenantPatchRequest;
import com.fxcom.logistics.dto.TenantResponse;
import com.fxcom.logistics.dto.TenantUpdateRequest;
import com.fxcom.logistics.model.Tenant;
import com.fxcom.logistics.service.TenantService;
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
@RequestMapping("/organizations")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Organizations", description = "Organization (Tenant) management APIs")
public class TenantController {
    
    private final TenantService tenantService;
    
    @PostMapping
    @Operation(
        summary = "Create Tenant",
        description = "Create a new organization (tenant). Returns the created tenant with generated ID."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Tenant created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<TenantResponse> createTenant(@Valid @RequestBody TenantCreateRequest request) {
        log.info("POST /organizations - Creating tenant");
        TenantResponse response = tenantService.createTenant(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    @GetMapping("/{id}")
    @Operation(
        summary = "Get Tenant by ID",
        description = "Get a specific tenant by its UUID. Returns tenant details including name, status, and timestamps."
    )
    public ResponseEntity<TenantResponse> getTenantById(
        @Parameter(description = "Organization ID") @PathVariable UUID id) {
        log.info("GET /organizations/{}", id);
        TenantResponse response = tenantService.getTenantById(id);
        return ResponseEntity.ok(response);
    }
    
    @GetMapping
    @Operation(
        summary = "Get All Tenants / Search Tenants",
        description = "Get all tenants with pagination. Supports filtering by status and name. Use query parameters: status (ACTIVE/INACTIVE), name (partial match), page (0-based), size, sort (field,direction)."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "List of tenants returned successfully"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<PagedResponse<TenantResponse>> searchTenants(
        @Parameter(description = "Status") @RequestParam(required = false) Tenant.TenantStatus status,
        @Parameter(description = "Name contains") @RequestParam(required = false) String name,
        @Parameter(description = "Start datetime (ISO-8601)") @RequestParam(required = false) 
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
        @Parameter(description = "End datetime (ISO-8601)") @RequestParam(required = false) 
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
        @Parameter(description = "Page index (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "50") int size,
        @Parameter(description = "Sort (field,direction)") @RequestParam(required = false, defaultValue = "updatedAt,desc") String sort) {
        log.info("GET /organizations - Searching tenants");
        PagedResponse<TenantResponse> response = tenantService.searchTenants(
            status, name, from, to, page, size, sort);
        return ResponseEntity.ok(response);
    }
    
    @PutMapping("/{id}")
    @Operation(
        summary = "Update Tenant (Full)",
        description = "Update tenant with full replace - all fields are required. Replaces entire tenant object."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Tenant updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "Tenant not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<TenantResponse> updateTenant(
        @Parameter(description = "Organization ID") @PathVariable UUID id,
        @Valid @RequestBody TenantUpdateRequest request) {
        log.info("PUT /organizations/{} - Updating tenant", id);
        TenantResponse response = tenantService.updateTenant(id, request);
        return ResponseEntity.ok(response);
    }
    
    @PatchMapping("/{id}")
    @Operation(
        summary = "Update Tenant (Partial)",
        description = "Update tenant partially - only provided fields will be updated. Other fields remain unchanged."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Tenant updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request data"),
        @ApiResponse(responseCode = "404", description = "Tenant not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<TenantResponse> patchTenant(
        @Parameter(description = "Organization ID") @PathVariable UUID id,
        @Valid @RequestBody TenantPatchRequest request) {
        log.info("PATCH /organizations/{} - Patching tenant", id);
        TenantResponse response = tenantService.patchTenant(id, request);
        return ResponseEntity.ok(response);
    }
    
    @DeleteMapping("/{id}")
    @Operation(
        summary = "Delete Tenant",
        description = "Delete a tenant by ID. Returns 204 No Content on success."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Tenant deleted successfully"),
        @ApiResponse(responseCode = "404", description = "Tenant not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Authentication required")
    })
    public ResponseEntity<Void> deleteTenant(
        @Parameter(description = "Organization ID") @PathVariable UUID id) {
        log.info("DELETE /organizations/{}", id);
        tenantService.deleteTenant(id);
        return ResponseEntity.noContent().build();
    }
}
