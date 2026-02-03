package com.fxcom.logistics.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fxcom.logistics.dto.StoreCreateRequest;
import com.fxcom.logistics.dto.StoreResponse;
import com.fxcom.logistics.model.Store;
import com.fxcom.logistics.model.Tenant;
import com.fxcom.logistics.repository.StoreRepository;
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
class StoreIntegrationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Autowired
    private TenantRepository tenantRepository;
    
    @Autowired
    private StoreRepository storeRepository;
    
    private Tenant tenant;
    
    @BeforeEach
    void setUp() {
        storeRepository.deleteAll();
        tenantRepository.deleteAll();
        
        tenant = Tenant.builder()
            .tenantName("Test Tenant")
            .status(Tenant.TenantStatus.ACTIVE)
            .build();
        tenant = tenantRepository.save(tenant);
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testCreateAndRetrieveStore() throws Exception {
        // Create store
        StoreCreateRequest request = StoreCreateRequest.builder()
            .code("STORE-001")
            .name("Test Store")
            .platform(Store.Platform.SHOPIFY)
            .status(Store.StoreStatus.ACTIVE)
            .build();
        
        String response = mockMvc.perform(post("/organizations/{orgId}/websites", tenant.getTenantId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").value("STORE-001"))
            .andExpect(jsonPath("$.name").value("Test Store"))
            .andReturn()
            .getResponse()
            .getContentAsString();
        
        // Extract store ID from response
        StoreResponse storeResponse = objectMapper.readValue(response, StoreResponse.class);
        UUID storeId = storeResponse.getId();
        
        // Retrieve store
        mockMvc.perform(get("/organizations/{orgId}/websites/{websiteId}", tenant.getTenantId(), storeId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(storeId.toString()))
            .andExpect(jsonPath("$.code").value("STORE-001"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testGetAllStores() throws Exception {
        // Create test stores
        Store store1 = Store.builder()
            .tenant(tenant)
            .storeCode("STORE-001")
            .storeName("Store 1")
            .platform(Store.Platform.SHOPIFY)
            .status(Store.StoreStatus.ACTIVE)
            .build();
        storeRepository.save(store1);
        
        Store store2 = Store.builder()
            .tenant(tenant)
            .storeCode("STORE-002")
            .storeName("Store 2")
            .platform(Store.Platform.MAGENTO)
            .status(Store.StoreStatus.ACTIVE)
            .build();
        storeRepository.save(store2);
        
        // Get all stores
        mockMvc.perform(get("/organizations/{orgId}/websites", tenant.getTenantId())
                .param("page", "0")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.totalElements").value(2));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testSearchStoresByCode() throws Exception {
        // Create store
        Store store = Store.builder()
            .tenant(tenant)
            .storeCode("STORE-001")
            .storeName("Test Store")
            .platform(Store.Platform.SHOPIFY)
            .status(Store.StoreStatus.ACTIVE)
            .build();
        storeRepository.save(store);
        
        // Search by code
        mockMvc.perform(get("/organizations/{orgId}/websites/search", tenant.getTenantId())
                .param("code", "STORE-001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data.length()").value(1));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testDeleteStore() throws Exception {
        // Create store
        Store store = Store.builder()
            .tenant(tenant)
            .storeCode("STORE-001")
            .storeName("To Be Deleted")
            .platform(Store.Platform.SHOPIFY)
            .status(Store.StoreStatus.ACTIVE)
            .build();
        store = storeRepository.save(store);
        
        // Delete store
        mockMvc.perform(delete("/organizations/{orgId}/websites/{websiteId}", 
                tenant.getTenantId(), store.getStoreId())
                .with(csrf()))
            .andExpect(status().isNoContent());
        
        // Verify deleted
        mockMvc.perform(get("/organizations/{orgId}/websites/{websiteId}", 
                tenant.getTenantId(), store.getStoreId()))
            .andExpect(status().isNotFound());
    }
}
