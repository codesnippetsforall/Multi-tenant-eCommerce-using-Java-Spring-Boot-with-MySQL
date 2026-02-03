package com.fxcom.logistics.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders", indexes = {
    @Index(name = "uk_order_external", columnList = "tenant_id,store_id,external_order_id", unique = true),
    @Index(name = "idx_orders_tenant_updated", columnList = "tenant_id,order_updated_at"),
    @Index(name = "idx_orders_store_updated", columnList = "store_id,order_updated_at"),
    @Index(name = "idx_orders_tenant_number", columnList = "tenant_id,external_order_number")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {
    
    @Id
    @Column(name = "order_id", columnDefinition = "BINARY(16)")
    @Convert(converter = com.fxcom.logistics.converter.UuidBinaryConverter.class)
    private UUID orderId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false, foreignKey = @ForeignKey(name = "fk_orders_tenant"))
    private Tenant tenant;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false, foreignKey = @ForeignKey(name = "fk_orders_store"))
    private Store store;
    
    @Column(name = "external_order_id", nullable = false, length = 128)
    private String externalOrderId;
    
    @Column(name = "external_order_number", length = 128)
    private String externalOrderNumber;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "order_status", nullable = false)
    @Builder.Default
    private OrderStatus orderStatus = OrderStatus.CREATED;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "financial_status", nullable = false)
    @Builder.Default
    private FinancialStatus financialStatus = FinancialStatus.UNKNOWN;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "fulfillment_status", nullable = false)
    @Builder.Default
    private FulfillmentOverallStatus fulfillmentStatus = FulfillmentOverallStatus.UNKNOWN;
    
    @Column(name = "customer_email", length = 320)
    private String customerEmail;
    
    @Column(name = "order_total_amount", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal orderTotalAmount = BigDecimal.ZERO;
    
    @Column(name = "currency", length = 3)
    private String currency;
    
    @Column(name = "order_created_at")
    private LocalDateTime orderCreatedAt;
    
    @Column(name = "order_updated_at")
    private LocalDateTime orderUpdatedAt;
    
    @Column(name = "ingested_at", nullable = false, updatable = false)
    private LocalDateTime ingestedAt;
    
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_payload_json", columnDefinition = "JSON")
    private String rawPayloadJson;
    
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> orderItems;
    
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Fulfillment> fulfillments;
    
    @PrePersist
    protected void onCreate() {
        if (orderId == null) {
            orderId = UUID.randomUUID();
        }
        if (ingestedAt == null) {
            ingestedAt = LocalDateTime.now();
        }
    }
    
    public enum OrderStatus {
        CREATED, CANCELLED, CLOSED
    }
    
    public enum FinancialStatus {
        UNKNOWN, PENDING, PAID, PARTIALLY_PAID, REFUNDED, PARTIALLY_REFUNDED, VOIDED
    }
    
    public enum FulfillmentOverallStatus {
        UNFULFILLED, PARTIAL, FULFILLED, CANCELLED, UNKNOWN
    }
}
