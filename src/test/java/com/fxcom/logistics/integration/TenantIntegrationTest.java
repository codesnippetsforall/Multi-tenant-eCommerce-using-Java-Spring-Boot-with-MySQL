package com.fxcom.logistics.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fxcom.logistics.dto.TenantCreateRequest;
import com.fxcom.logistics.dto.TenantResponse;
import com.fxcom.logistics.dto.TenantUpdateRequest;
import com.fxcom.logistics.model.Tenant;
import com.fxcom.logistics.repository.TenantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TenantIntegrationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Autowired
    private TenantRepository tenantRepository;
    
    @BeforeEach
    void setUp() {
        tenantRepository.deleteAll();
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testCreateAndRetrieveTenant() throws Exception {
        // Create tenant
        TenantCreateRequest request = TenantCreateRequest.builder()
            .name("Test Organization")
            .status(TenantCreateRequest.TenantStatus.ACTIVE)
            .build();
        
        String response = mockMvc.perform(post("/organizations")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Test Organization"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andReturn()
            .getResponse()
            .getContentAsString();
        
        // Extract tenant ID from response
        TenantResponse tenantResponse = objectMapper.readValue(response, TenantResponse.class);
        UUID tenantId = tenantResponse.getId();
        
        // Retrieve tenant
        mockMvc.perform(get("/organizations/{id}", tenantId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(tenantId.toString()))
            .andExpect(jsonPath("$.name").value("Test Organization"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testUpdateTenant() throws Exception {
        // Create tenant first
        Tenant tenant = Tenant.builder()
            .tenantName("Original Name")
            .status(Tenant.TenantStatus.ACTIVE)
            .build();
        tenant = tenantRepository.save(tenant);
        
        // Update tenant
        TenantUpdateRequest updateRequest = TenantUpdateRequest.builder()
            .name("Updated Name")
            .status(TenantUpdateRequest.TenantStatus.ACTIVE)
            .build();
        
        mockMvc.perform(put("/organizations/{id}", tenant.getTenantId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Updated Name"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testGetAllTenants() throws Exception {
        // Create test tenants
        Tenant tenant1 = Tenant.builder()
            .tenantName("Tenant 1")
            .status(Tenant.TenantStatus.ACTIVE)
            .build();
        tenantRepository.save(tenant1);
        
        Tenant tenant2 = Tenant.builder()
            .tenantName("Tenant 2")
            .status(Tenant.TenantStatus.ACTIVE)
            .build();
        tenantRepository.save(tenant2);
        
        // Get all tenants
        mockMvc.perform(get("/organizations")
                .param("page", "0")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.totalElements").value(2));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testDeleteTenant() throws Exception {
        // Create tenant
        Tenant tenant = Tenant.builder()
            .tenantName("To Be Deleted")
            .status(Tenant.TenantStatus.ACTIVE)
            .build();
        tenant = tenantRepository.save(tenant);
        
        // Delete tenant
        mockMvc.perform(delete("/organizations/{id}", tenant.getTenantId())
                .with(csrf()))
            .andExpect(status().isNoContent());
        
        // Verify deleted
        mockMvc.perform(get("/organizations/{id}", tenant.getTenantId()))
            .andExpect(status().isNotFound());
    }
}
