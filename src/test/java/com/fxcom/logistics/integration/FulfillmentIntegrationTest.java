package com.fxcom.logistics.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fxcom.logistics.dto.FulfillmentCreateRequest;
import com.fxcom.logistics.dto.FulfillmentResponse;
import com.fxcom.logistics.model.Fulfillment;
import com.fxcom.logistics.model.Order;
import com.fxcom.logistics.model.Store;
import com.fxcom.logistics.model.Tenant;
import com.fxcom.logistics.repository.FulfillmentRepository;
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
class FulfillmentIntegrationTest {
    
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
    
    @Autowired
    private FulfillmentRepository fulfillmentRepository;
    
    private Tenant tenant;
    private Store store;
    private Order order;
    
    @BeforeEach
    void setUp() {
        fulfillmentRepository.deleteAll();
        orderRepository.deleteAll();
        storeRepository.deleteAll();
        tenantRepository.deleteAll();
        
        tenant = Tenant.builder()
            .tenantName("Test Tenant")
            .status(Tenant.TenantStatus.ACTIVE)
            .build();
        tenant = tenantRepository.save(tenant);
        
        store = Store.builder()
            .tenant(tenant)
            .storeCode("STORE-001")
            .storeName("Test Store")
            .platform(Store.Platform.SHOPIFY)
            .status(Store.StoreStatus.ACTIVE)
            .build();
        store = storeRepository.save(store);
        
        order = Order.builder()
            .tenant(tenant)
            .store(store)
            .externalOrderId("EXT-123")
            .orderTotalAmount(new BigDecimal("99.99"))
            .orderStatus(Order.OrderStatus.CREATED)
            .financialStatus(Order.FinancialStatus.PAID)
            .fulfillmentStatus(Order.FulfillmentOverallStatus.UNFULFILLED)
            .build();
        order = orderRepository.save(order);
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testCreateAndRetrieveFulfillment() throws Exception {
        // Create fulfillment
        FulfillmentCreateRequest request = FulfillmentCreateRequest.builder()
            .externalFulfillmentId("FULF-001")
            .status(FulfillmentCreateRequest.FulfillmentStatus.CREATED)
            .carrier("UPS")
            .build();
        
        String response = mockMvc.perform(post("/orders/{orderId}/fulfillments", order.getOrderId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.externalFulfillmentId").value("FULF-001"))
            .andExpect(jsonPath("$.carrier").value("UPS"))
            .andReturn()
            .getResponse()
            .getContentAsString();
        
        // Extract fulfillment ID from response
        FulfillmentResponse fulfillmentResponse = objectMapper.readValue(response, FulfillmentResponse.class);
        UUID fulfillmentId = fulfillmentResponse.getId();
        
        // Retrieve fulfillment
        mockMvc.perform(get("/orders/{orderId}/fulfillments/{fulfillmentId}", 
                order.getOrderId(), fulfillmentId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(fulfillmentId.toString()))
            .andExpect(jsonPath("$.externalFulfillmentId").value("FULF-001"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testGetAllFulfillments() throws Exception {
        // Refresh order to ensure it's properly loaded
        order = orderRepository.findById(order.getOrderId()).orElseThrow();
        
        // Create test fulfillments with tenant set
        Fulfillment fulfillment1 = Fulfillment.builder()
            .order(order)
            .tenant(tenant)  // Ensure tenant is set
            .externalFulfillmentId("FULF-001")
            .fulfillmentStatus(Fulfillment.FulfillmentStatus.CREATED)
            .build();
        fulfillment1 = fulfillmentRepository.save(fulfillment1);
        
        Fulfillment fulfillment2 = Fulfillment.builder()
            .order(order)
            .tenant(tenant)  // Ensure tenant is set
            .externalFulfillmentId("FULF-002")
            .fulfillmentStatus(Fulfillment.FulfillmentStatus.SHIPPED)
            .build();
        fulfillment2 = fulfillmentRepository.save(fulfillment2);
        
        // Flush to ensure entities are persisted
        fulfillmentRepository.flush();
        
        // Get all fulfillments
        mockMvc.perform(get("/orders/{orderId}/fulfillments", order.getOrderId())
                .param("page", "0")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray())
            .andExpect(jsonPath("$.totalElements").value(2));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testDeleteFulfillment() throws Exception {
        // Create fulfillment with tenant set
        Fulfillment fulfillment = Fulfillment.builder()
            .order(order)
            .tenant(tenant)  // Ensure tenant is set
            .externalFulfillmentId("FULF-001")
            .fulfillmentStatus(Fulfillment.FulfillmentStatus.CREATED)
            .build();
        fulfillment = fulfillmentRepository.save(fulfillment);
        
        // Delete fulfillment
        mockMvc.perform(delete("/orders/{orderId}/fulfillments/{fulfillmentId}", 
                order.getOrderId(), fulfillment.getFulfillmentId())
                .with(csrf()))
            .andExpect(status().isNoContent());
        
        // Verify deleted
        mockMvc.perform(get("/orders/{orderId}/fulfillments/{fulfillmentId}", 
                order.getOrderId(), fulfillment.getFulfillmentId()))
            .andExpect(status().isNotFound());
    }
}
