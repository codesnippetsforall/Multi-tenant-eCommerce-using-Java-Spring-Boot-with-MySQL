package com.fxcom.logistics.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fxcom.logistics.dto.OrderCreateRequest;
import com.fxcom.logistics.dto.OrderResponse;
import com.fxcom.logistics.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
class OrderControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @MockBean
    private OrderService orderService;
    
    @Test
    @WithMockUser(roles = "USER")
    void testCreateOrder() throws Exception {
        UUID orgId = UUID.randomUUID();
        UUID websiteId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        
        OrderCreateRequest request = OrderCreateRequest.builder()
            .orgId(orgId)
            .websiteId(websiteId)
            .externalOrderId("EXT-123")
            .orderTotal(new BigDecimal("99.99"))
            .status(OrderCreateRequest.OrderStatus.CREATED)
            .build();
        
        OrderResponse response = OrderResponse.builder()
            .id(orderId)
            .orgId(orgId)
            .websiteId(websiteId)
            .externalOrderId("EXT-123")
            .orderTotal(new BigDecimal("99.99"))
            .status(OrderResponse.OrderStatus.CREATED)
            .build();
        
        when(orderService.createOrUpdateOrder(any(OrderCreateRequest.class))).thenReturn(response);
        
        mockMvc.perform(post("/orders")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(orderId.toString()))
            .andExpect(jsonPath("$.externalOrderId").value("EXT-123"))
            .andExpect(jsonPath("$.orderTotal").value(99.99));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testGetOrderById() throws Exception {
        UUID orderId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        UUID websiteId = UUID.randomUUID();
        
        OrderResponse response = OrderResponse.builder()
            .id(orderId)
            .orgId(orgId)
            .websiteId(websiteId)
            .externalOrderId("EXT-123")
            .build();
        
        when(orderService.getOrderById(orderId)).thenReturn(response);
        
        mockMvc.perform(get("/orders/{orderId}", orderId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(orderId.toString()))
            .andExpect(jsonPath("$.externalOrderId").value("EXT-123"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testCreateOrderValidation() throws Exception {
        OrderCreateRequest request = OrderCreateRequest.builder()
            .build(); // Missing required fields
        
        mockMvc.perform(post("/orders")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }
    
    @Test
    void testUnauthorizedAccess() throws Exception {
        mockMvc.perform(get("/orders/{orderId}", UUID.randomUUID()))
            .andExpect(status().isUnauthorized());
    }
}
