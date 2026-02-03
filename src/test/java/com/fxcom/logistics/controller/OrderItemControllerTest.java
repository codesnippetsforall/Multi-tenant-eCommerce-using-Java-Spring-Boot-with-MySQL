package com.fxcom.logistics.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fxcom.logistics.dto.OrderItemCreateRequest;
import com.fxcom.logistics.dto.OrderItemResponse;
import com.fxcom.logistics.service.OrderItemService;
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

@WebMvcTest(OrderItemController.class)
class OrderItemControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @MockBean
    private OrderItemService orderItemService;
    
    @Test
    @WithMockUser(roles = "USER")
    void testCreateOrderItem() throws Exception {
        UUID orderId = UUID.randomUUID();
        UUID orderItemId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        
        OrderItemCreateRequest request = OrderItemCreateRequest.builder()
            .externalLineItemId("LINE-001")
            .sku("SKU-123")
            .title("Test Product")
            .quantityOrdered(2)
            .unitPrice(new BigDecimal("29.99"))
            .build();
        
        OrderItemResponse response = OrderItemResponse.builder()
            .id(orderItemId)
            .orderId(orderId)
            .orgId(orgId)
            .externalLineItemId("LINE-001")
            .sku("SKU-123")
            .title("Test Product")
            .quantityOrdered(2)
            .unitPrice(new BigDecimal("29.99"))
            .build();
        
        when(orderItemService.createOrderItem(any(UUID.class), any(OrderItemCreateRequest.class)))
            .thenReturn(response);
        
        mockMvc.perform(post("/orders/{orderId}/items", orderId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(orderItemId.toString()))
            .andExpect(jsonPath("$.externalLineItemId").value("LINE-001"))
            .andExpect(jsonPath("$.sku").value("SKU-123"))
            .andExpect(jsonPath("$.quantityOrdered").value(2))
            .andExpect(jsonPath("$.unitPrice").value(29.99));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testGetOrderItemById() throws Exception {
        UUID orderId = UUID.randomUUID();
        UUID orderItemId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        
        OrderItemResponse response = OrderItemResponse.builder()
            .id(orderItemId)
            .orderId(orderId)
            .orgId(orgId)
            .externalLineItemId("LINE-001")
            .sku("SKU-123")
            .title("Test Product")
            .quantityOrdered(2)
            .unitPrice(new BigDecimal("29.99"))
            .build();
        
        when(orderItemService.getOrderItemById(orderId, orderItemId)).thenReturn(response);
        
        mockMvc.perform(get("/orders/{orderId}/items/{orderItemId}", orderId, orderItemId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(orderItemId.toString()))
            .andExpect(jsonPath("$.externalLineItemId").value("LINE-001"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testDeleteOrderItem() throws Exception {
        UUID orderId = UUID.randomUUID();
        UUID orderItemId = UUID.randomUUID();
        
        mockMvc.perform(delete("/orders/{orderId}/items/{orderItemId}", orderId, orderItemId)
                .with(csrf()))
            .andExpect(status().isNoContent());
    }
}
