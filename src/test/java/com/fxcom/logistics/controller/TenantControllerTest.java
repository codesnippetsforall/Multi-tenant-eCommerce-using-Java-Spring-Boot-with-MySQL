package com.fxcom.logistics.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.dto.TenantCreateRequest;
import com.fxcom.logistics.dto.TenantResponse;
import com.fxcom.logistics.dto.TenantUpdateRequest;
import com.fxcom.logistics.model.Tenant;
import com.fxcom.logistics.service.TenantService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TenantController.class)
class TenantControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @MockBean
    private TenantService tenantService;
    
    private UUID tenantId = UUID.randomUUID();
    
    @Test
    @WithMockUser(roles = "USER")
    void testCreateTenant() throws Exception {
        TenantCreateRequest request = TenantCreateRequest.builder()
            .name("Test Organization")
            .status(TenantCreateRequest.TenantStatus.ACTIVE)
            .build();
        
        TenantResponse response = TenantResponse.builder()
            .id(tenantId)
            .name("Test Organization")
            .status(TenantResponse.TenantStatus.ACTIVE)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        
        when(tenantService.createTenant(any(TenantCreateRequest.class))).thenReturn(response);
        
        mockMvc.perform(post("/organizations")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(tenantId.toString()))
            .andExpect(jsonPath("$.name").value("Test Organization"))
            .andExpect(jsonPath("$.status").value("ACTIVE"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testGetTenantById() throws Exception {
        TenantResponse response = TenantResponse.builder()
            .id(tenantId)
            .name("Test Organization")
            .status(TenantResponse.TenantStatus.ACTIVE)
            .build();
        
        when(tenantService.getTenantById(tenantId)).thenReturn(response);
        
        mockMvc.perform(get("/organizations/{id}", tenantId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(tenantId.toString()))
            .andExpect(jsonPath("$.name").value("Test Organization"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testGetAllTenants() throws Exception {
        TenantResponse tenant1 = TenantResponse.builder()
            .id(tenantId)
            .name("Organization 1")
            .status(TenantResponse.TenantStatus.ACTIVE)
            .build();
        
        TenantResponse tenant2 = TenantResponse.builder()
            .id(UUID.randomUUID())
            .name("Organization 2")
            .status(TenantResponse.TenantStatus.ACTIVE)
            .build();
        
        PagedResponse<TenantResponse> pagedResponse = PagedResponse.of(
            Arrays.asList(tenant1, tenant2), 0, 10, 2L);
        
        when(tenantService.searchTenants(any(), any(), any(), any(), anyInt(), anyInt(), anyString()))
            .thenReturn(pagedResponse);
        
        mockMvc.perform(get("/organizations")
                .param("page", "0")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.totalElements").value(2));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testUpdateTenant() throws Exception {
        TenantUpdateRequest request = TenantUpdateRequest.builder()
            .name("Updated Organization")
            .status(TenantUpdateRequest.TenantStatus.ACTIVE)
            .build();
        
        TenantResponse response = TenantResponse.builder()
            .id(tenantId)
            .name("Updated Organization")
            .status(TenantResponse.TenantStatus.ACTIVE)
            .build();
        
        when(tenantService.updateTenant(eq(tenantId), any(TenantUpdateRequest.class)))
            .thenReturn(response);
        
        mockMvc.perform(put("/organizations/{id}", tenantId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Updated Organization"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testPatchTenant() throws Exception {
        TenantResponse response = TenantResponse.builder()
            .id(tenantId)
            .name("Test Organization")
            .status(TenantResponse.TenantStatus.INACTIVE)
            .build();
        
        when(tenantService.patchTenant(eq(tenantId), any()))
            .thenReturn(response);
        
        mockMvc.perform(patch("/organizations/{id}", tenantId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"INACTIVE\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INACTIVE"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testDeleteTenant() throws Exception {
        mockMvc.perform(delete("/organizations/{id}", tenantId)
                .with(csrf()))
            .andExpect(status().isNoContent());
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testCreateTenantValidation() throws Exception {
        TenantCreateRequest request = TenantCreateRequest.builder()
            .build(); // Missing required name field
        
        mockMvc.perform(post("/organizations")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }
    
    @Test
    void testUnauthorizedAccess() throws Exception {
        mockMvc.perform(get("/organizations/{id}", tenantId))
            .andExpect(status().isUnauthorized());
    }
}
