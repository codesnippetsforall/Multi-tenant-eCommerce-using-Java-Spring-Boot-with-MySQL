package com.fxcom.logistics.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fxcom.logistics.dto.FulfillmentCreateRequest;
import com.fxcom.logistics.dto.FulfillmentResponse;
import com.fxcom.logistics.dto.PagedResponse;
import com.fxcom.logistics.model.Fulfillment;
import com.fxcom.logistics.service.FulfillmentService;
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

@WebMvcTest(FulfillmentController.class)
class FulfillmentControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @MockBean
    private FulfillmentService fulfillmentService;
    
    private UUID orderId = UUID.randomUUID();
    private UUID fulfillmentId = UUID.randomUUID();
    
    @Test
    @WithMockUser(roles = "USER")
    void testCreateFulfillment() throws Exception {
        FulfillmentCreateRequest request = FulfillmentCreateRequest.builder()
            .externalFulfillmentId("FULF-001")
            .status(FulfillmentCreateRequest.FulfillmentStatus.CREATED)
            .carrier("UPS")
            .build();
        
        FulfillmentResponse response = FulfillmentResponse.builder()
            .id(fulfillmentId)
            .orderId(orderId)
            .externalFulfillmentId("FULF-001")
            .status(FulfillmentResponse.FulfillmentStatus.CREATED)
            .carrier("UPS")
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        
        when(fulfillmentService.createFulfillment(eq(orderId), any(FulfillmentCreateRequest.class)))
            .thenReturn(response);
        
        mockMvc.perform(post("/orders/{orderId}/fulfillments", orderId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(fulfillmentId.toString()))
            .andExpect(jsonPath("$.externalFulfillmentId").value("FULF-001"))
            .andExpect(jsonPath("$.carrier").value("UPS"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testGetFulfillmentById() throws Exception {
        FulfillmentResponse response = FulfillmentResponse.builder()
            .id(fulfillmentId)
            .orderId(orderId)
            .externalFulfillmentId("FULF-001")
            .build();
        
        when(fulfillmentService.getFulfillmentById(orderId, fulfillmentId)).thenReturn(response);
        
        mockMvc.perform(get("/orders/{orderId}/fulfillments/{fulfillmentId}", orderId, fulfillmentId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(fulfillmentId.toString()))
            .andExpect(jsonPath("$.externalFulfillmentId").value("FULF-001"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testGetAllFulfillments() throws Exception {
        FulfillmentResponse fulfillment1 = FulfillmentResponse.builder()
            .id(fulfillmentId)
            .orderId(orderId)
            .externalFulfillmentId("FULF-001")
            .build();
        
        FulfillmentResponse fulfillment2 = FulfillmentResponse.builder()
            .id(UUID.randomUUID())
            .orderId(orderId)
            .externalFulfillmentId("FULF-002")
            .build();
        
        PagedResponse<FulfillmentResponse> pagedResponse = PagedResponse.of(
            Arrays.asList(fulfillment1, fulfillment2), 0, 10, 2L);
        
        when(fulfillmentService.listFulfillments(any(), any(), any(), any(), any(), anyInt(), anyInt(), anyString()))
            .thenReturn(pagedResponse);
        
        mockMvc.perform(get("/orders/{orderId}/fulfillments", orderId)
                .param("page", "0")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.totalElements").value(2));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testDeleteFulfillment() throws Exception {
        mockMvc.perform(delete("/orders/{orderId}/fulfillments/{fulfillmentId}", orderId, fulfillmentId)
                .with(csrf()))
            .andExpect(status().isNoContent());
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testSearchFulfillmentsByExternalId() throws Exception {
        FulfillmentResponse fulfillment = FulfillmentResponse.builder()
            .id(fulfillmentId)
            .externalFulfillmentId("FULF-001")
            .build();
        
        PagedResponse<FulfillmentResponse> pagedResponse = PagedResponse.of(
            Arrays.asList(fulfillment), 0, 10, 1L);
        
        when(fulfillmentService.searchFulfillmentsByExternal(eq(orderId), anyString(), anyInt(), anyInt()))
            .thenReturn(pagedResponse);
        
        mockMvc.perform(get("/orders/{orderId}/fulfillments/search", orderId)
                .param("externalFulfillmentId", "FULF-001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1));
    }
}
