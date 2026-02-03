package com.fxcom.logistics.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fxcom.logistics.dto.OrderCreateRequest;
import com.fxcom.logistics.dto.OrderResponse;
import com.fxcom.logistics.model.Order;
import com.fxcom.logistics.model.Store;
import com.fxcom.logistics.model.Tenant;
import com.fxcom.logistics.repository.OrderRepository;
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

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrderIntegrationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Autowired
    private TenantRepository tenantRepository;
    
    @Autowired
    private StoreRepository storeRepository;
    
    @Autowired
    private OrderRepository orderRepository;
    
    private Tenant tenant;
    private Store store;
    
    @BeforeEach
    void setUp() {
        // Clean up
        orderRepository.deleteAll();
        storeRepository.deleteAll();
        tenantRepository.deleteAll();
        
        // Create test data
        tenant = Tenant.builder()
            .tenantName("Test Tenant")
            .build();
        tenant = tenantRepository.save(tenant);
        
        store = Store.builder()
            .tenant(tenant)
            .storeCode("STORE-001")
            .storeName("Test Store")
            .build();
        store = storeRepository.save(store);
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testCreateAndRetrieveOrder() throws Exception {
        // Create order
        OrderCreateRequest request = OrderCreateRequest.builder()
            .orgId(tenant.getTenantId())
            .websiteId(store.getStoreId())
            .externalOrderId("EXT-123")
            .externalOrderNumber("ORD-123")
            .orderTotal(new BigDecimal("99.99"))
            .status(OrderCreateRequest.OrderStatus.CREATED)
            .build();
        
        String response = mockMvc.perform(post("/orders")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.externalOrderId").value("EXT-123"))
            .andExpect(jsonPath("$.orderTotal").value(99.99))
            .andReturn()
            .getResponse()
            .getContentAsString();
        
        // Extract order ID from response
        OrderResponse orderResponse = objectMapper.readValue(response, OrderResponse.class);
        UUID orderId = orderResponse.getId();
        
        // Retrieve order
        mockMvc.perform(get("/orders/{orderId}", orderId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(orderId.toString()))
            .andExpect(jsonPath("$.externalOrderId").value("EXT-123"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testSearchOrders() throws Exception {
        // Create an order first
        Order order = Order.builder()
            .tenant(tenant)
            .store(store)
            .externalOrderId("EXT-123")
            .orderTotalAmount(new BigDecimal("99.99"))
            .orderStatus(Order.OrderStatus.CREATED)
            .build();
        orderRepository.save(order);
        
        // Search orders
        mockMvc.perform(get("/orders")
                .param("orgId", tenant.getTenantId().toString())
                .param("page", "0")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.totalElements").value(1));
    }
}
