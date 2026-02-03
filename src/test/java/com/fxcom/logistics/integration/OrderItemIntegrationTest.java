package com.fxcom.logistics.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fxcom.logistics.dto.OrderItemCreateRequest;
import com.fxcom.logistics.dto.OrderItemResponse;
import com.fxcom.logistics.model.Order;
import com.fxcom.logistics.model.OrderItem;
import com.fxcom.logistics.model.Store;
import com.fxcom.logistics.model.Tenant;
import com.fxcom.logistics.repository.OrderItemRepository;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrderItemIntegrationTest {
    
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
    private OrderItemRepository orderItemRepository;
    
    private Tenant tenant;
    private Store store;
    private Order order;
    
    @BeforeEach
    void setUp() {
        orderItemRepository.deleteAll();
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
    void testCreateAndRetrieveOrderItem() throws Exception {
        // Create order item
        OrderItemCreateRequest request = OrderItemCreateRequest.builder()
            .externalLineItemId("LINE-001")
            .sku("SKU-123")
            .title("Test Product")
            .quantityOrdered(2)
            .unitPrice(new BigDecimal("29.99"))
            .build();
        
        String responseJson = mockMvc.perform(post("/orders/{orderId}/items", order.getOrderId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.externalLineItemId").value("LINE-001"))
            .andExpect(jsonPath("$.sku").value("SKU-123"))
            .andExpect(jsonPath("$.quantityOrdered").value(2))
            .andExpect(jsonPath("$.unitPrice").value(29.99))
            .andReturn()
            .getResponse()
            .getContentAsString();
        
        OrderItemResponse response = objectMapper.readValue(responseJson, OrderItemResponse.class);
        UUID orderItemId = response.getId();
        
        // Retrieve order item
        mockMvc.perform(get("/orders/{orderId}/items/{orderItemId}", order.getOrderId(), orderItemId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(orderItemId.toString()))
            .andExpect(jsonPath("$.externalLineItemId").value("LINE-001"))
            .andExpect(jsonPath("$.sku").value("SKU-123"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testGetAllOrderItems() throws Exception {
        // Create order items
        OrderItem item1 = OrderItem.builder()
            .order(order)
            .tenant(tenant)
            .externalLineItemId("LINE-001")
            .sku("SKU-123")
            .title("Product 1")
            .quantityOrdered(2)
            .unitPrice(new BigDecimal("29.99"))
            .build();
        orderItemRepository.save(item1);
        
        OrderItem item2 = OrderItem.builder()
            .order(order)
            .tenant(tenant)
            .externalLineItemId("LINE-002")
            .sku("SKU-456")
            .title("Product 2")
            .quantityOrdered(1)
            .unitPrice(new BigDecimal("39.99"))
            .build();
        orderItemRepository.save(item2);
        
        orderItemRepository.flush();
        
        // Get all order items
        mockMvc.perform(get("/orders/{orderId}/items", order.getOrderId())
                .param("page", "0")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.data[0].externalLineItemId").exists())
            .andExpect(jsonPath("$.data[1].externalLineItemId").exists());
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testUpdateOrderItem() throws Exception {
        // Create order item
        OrderItem item = OrderItem.builder()
            .order(order)
            .tenant(tenant)
            .externalLineItemId("LINE-001")
            .sku("SKU-123")
            .title("Original Product")
            .quantityOrdered(2)
            .unitPrice(new BigDecimal("29.99"))
            .build();
        item = orderItemRepository.save(item);
        orderItemRepository.flush();
        
        // Update order item
        String updateJson = """
            {
                "externalLineItemId": "LINE-001",
                "sku": "SKU-456",
                "title": "Updated Product",
                "quantityOrdered": 3,
                "unitPrice": 39.99
            }
            """;
        
        mockMvc.perform(put("/orders/{orderId}/items/{orderItemId}", order.getOrderId(), item.getOrderItemId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateJson))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sku").value("SKU-456"))
            .andExpect(jsonPath("$.title").value("Updated Product"))
            .andExpect(jsonPath("$.quantityOrdered").value(3))
            .andExpect(jsonPath("$.unitPrice").value(39.99));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testDeleteOrderItem() throws Exception {
        // Create order item
        OrderItem item = OrderItem.builder()
            .order(order)
            .tenant(tenant)
            .externalLineItemId("LINE-001")
            .sku("SKU-123")
            .title("Test Product")
            .quantityOrdered(2)
            .unitPrice(new BigDecimal("29.99"))
            .build();
        item = orderItemRepository.save(item);
        orderItemRepository.flush();
        
        UUID orderItemId = item.getOrderItemId();
        
        // Delete order item
        mockMvc.perform(delete("/orders/{orderId}/items/{orderItemId}", order.getOrderId(), orderItemId)
                .with(csrf()))
            .andExpect(status().isNoContent());
        
        // Verify deleted
        assertFalse(orderItemRepository.findById(orderItemId).isPresent());
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void testSearchOrderItemsByExternalId() throws Exception {
        // Create order items
        OrderItem item1 = OrderItem.builder()
            .order(order)
            .tenant(tenant)
            .externalLineItemId("LINE-001")
            .sku("SKU-123")
            .title("Product 1")
            .quantityOrdered(2)
            .unitPrice(new BigDecimal("29.99"))
            .build();
        orderItemRepository.save(item1);
        
        OrderItem item2 = OrderItem.builder()
            .order(order)
            .tenant(tenant)
            .externalLineItemId("LINE-002")
            .sku("SKU-456")
            .title("Product 2")
            .quantityOrdered(1)
            .unitPrice(new BigDecimal("39.99"))
            .build();
        orderItemRepository.save(item2);
        
        orderItemRepository.flush();
        
        // Search by external line item ID
        mockMvc.perform(get("/orders/{orderId}/items/search", order.getOrderId())
                .param("externalLineItemId", "LINE-001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].externalLineItemId").value("LINE-001"));
    }
}
