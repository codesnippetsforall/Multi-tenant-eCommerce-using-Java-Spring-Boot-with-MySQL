package com.fxcom.logistics.repository;

import com.fxcom.logistics.model.OrderItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {
    
    /**
     * Find order item by tenant, order, and external line item ID
     */
    Optional<OrderItem> findByTenantTenantIdAndOrderOrderIdAndExternalLineItemId(
        UUID tenantId, UUID orderId, String externalLineItemId
    );
    
    /**
     * Find all order items for a specific order
     */
    Page<OrderItem> findByOrderOrderId(UUID orderId, Pageable pageable);
    
    /**
     * Find all order items for a tenant and order
     */
    Page<OrderItem> findByTenantTenantIdAndOrderOrderId(
        UUID tenantId, UUID orderId, Pageable pageable
    );
    
    /**
     * Search order items by SKU within a tenant
     */
    @Query("SELECT oi FROM OrderItem oi WHERE oi.tenant.tenantId = :tenantId AND " +
           "(:orderId IS NULL OR oi.order.orderId = :orderId) AND " +
           "(:sku IS NULL OR oi.sku = :sku) AND " +
           "(:externalLineItemId IS NULL OR oi.externalLineItemId = :externalLineItemId)")
    Page<OrderItem> searchOrderItems(
        @Param("tenantId") UUID tenantId,
        @Param("orderId") UUID orderId,
        @Param("sku") String sku,
        @Param("externalLineItemId") String externalLineItemId,
        Pageable pageable
    );
    
    /**
     * Find order item by order and order item ID
     */
    Optional<OrderItem> findByOrderOrderIdAndOrderItemId(UUID orderId, UUID orderItemId);
}
