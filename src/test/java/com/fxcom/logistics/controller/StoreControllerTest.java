package com.fxcom.logistics.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.dto.StoreCreateRequest;
import com.fxcom.logistics.dto.StoreResponse;
import com.fxcom.logistics.dto.StoreUpdateRequest;
import com.fxcom.logistics.model.Store;
import com.fxcom.logistics.service.StoreService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StoreController.class)
class StoreControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @MockBean
    private StoreService storeService;
    
    private UUID orgId = UUID.randomUUID();
    private UUID storeId = UUID.randomUUID();
    
    @Test
    @WithMockUser(roles = "USER")
    void testCreateStore() throws Exception {
        StoreCreateRequest request = StoreCreateRequest.builder()
            .code("STORE-001")
            .name("Test Store")
            .platform(Store.Platform.SHOPIFY)
            .status(Store.StoreStatus.ACTIVE)
            .build();
        
        StoreResponse response = StoreResponse.builder()
            .id(storeId)
            .orgId(orgId)
            .code("STORE-001")
            .name("Test Store")
            .platform(Store.Platform.SHOPIFY)
            .status(Store.StoreStatus.ACTIVE)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        
        when(storeService.createStore(eq(orgId), any(StoreCreateRequest.class))).thenReturn(response);
        
        mockMvc.perform(post("/organizations/{orgId}/websites", orgId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(storeId.toString()))
            .andExpect(jsonPath("$.code").value("STORE-001"))
            .andExpect(jsonPath("$.name").value("Test Store"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testGetAllStores() throws Exception {
        StoreResponse store1 = StoreResponse.builder()
            .id(storeId)
            .orgId(orgId)
            .code("STORE-001")
            .name("Store 1")
            .build();
        
        StoreResponse store2 = StoreResponse.builder()
            .id(UUID.randomUUID())
            .orgId(orgId)
            .code("STORE-002")
            .name("Store 2")
            .build();
        
        PagedResponse<StoreResponse> pagedResponse = PagedResponse.of(
            Arrays.asList(store1, store2), 0, 10, 2L);
        
        when(storeService.searchStores(any(), any(), any(), any(), any(), any(), any(), anyInt(), anyInt(), anyString()))
            .thenReturn(pagedResponse);
        
        mockMvc.perform(get("/organizations/{orgId}/websites", orgId)
                .param("page", "0")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.totalElements").value(2));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testGetStoreById() throws Exception {
        StoreResponse response = StoreResponse.builder()
            .id(storeId)
            .orgId(orgId)
            .code("STORE-001")
            .name("Test Store")
            .build();
        
        when(storeService.getStoreById(orgId, storeId)).thenReturn(response);
        
        mockMvc.perform(get("/organizations/{orgId}/websites/{websiteId}", orgId, storeId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(storeId.toString()))
            .andExpect(jsonPath("$.code").value("STORE-001"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testUpdateStore() throws Exception {
        StoreUpdateRequest request = StoreUpdateRequest.builder()
            .code("UPDATED-001")
            .name("Updated Store")
            .platform(Store.Platform.SHOPIFY)
            .status(Store.StoreStatus.ACTIVE)
            .build();
        
        StoreResponse response = StoreResponse.builder()
            .id(storeId)
            .code("UPDATED-001")
            .name("Updated Store")
            .build();
        
        when(storeService.updateStore(eq(orgId), eq(storeId), any(StoreUpdateRequest.class)))
            .thenReturn(response);
        
        mockMvc.perform(put("/organizations/{orgId}/websites/{websiteId}", orgId, storeId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("UPDATED-001"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testPatchStore() throws Exception {
        StoreResponse response = StoreResponse.builder()
            .id(storeId)
            .status(Store.StoreStatus.INACTIVE)
            .build();
        
        when(storeService.patchStore(eq(orgId), eq(storeId), any()))
            .thenReturn(response);
        
        mockMvc.perform(patch("/organizations/{orgId}/websites/{websiteId}", orgId, storeId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"INACTIVE\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INACTIVE"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testDeleteStore() throws Exception {
        mockMvc.perform(delete("/organizations/{orgId}/websites/{websiteId}", orgId, storeId)
                .with(csrf()))
            .andExpect(status().isNoContent());
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testSearchStoresByCode() throws Exception {
        StoreResponse store = StoreResponse.builder()
            .id(storeId)
            .code("STORE-001")
            .build();
        
        PagedResponse<StoreResponse> pagedResponse = PagedResponse.of(
            Arrays.asList(store), 0, 10, 1L);
        
        when(storeService.searchStoresByCodeOrDomain(any(), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(pagedResponse);
        
        mockMvc.perform(get("/organizations/{orgId}/websites/search", orgId)
                .param("code", "STORE-001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1));
    }
}
