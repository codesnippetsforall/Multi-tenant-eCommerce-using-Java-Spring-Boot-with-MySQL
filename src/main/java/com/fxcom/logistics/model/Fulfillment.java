package com.fxcom.logistics.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "fulfillments", indexes = {
    @Index(name = "uk_fulfillment_external", columnList = "tenant_id,order_id,external_fulfillment_id", unique = true),
    @Index(name = "idx_fulfillments_tenant_order", columnList = "tenant_id,order_id"),
    @Index(name = "idx_fulfillments_tenant_updated", columnList = "tenant_id,updated_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Fulfillment {
    
    @Id
    @Column(name = "fulfillment_id", columnDefinition = "BINARY(16)")
    @Convert(converter = com.fxcom.logistics.converter.UuidBinaryConverter.class)
    private UUID fulfillmentId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false, foreignKey = @ForeignKey(name = "fk_fulfillments_tenant"))
    private Tenant tenant;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false, foreignKey = @ForeignKey(name = "fk_fulfillments_order"))
    private Order order;
    
    @Column(name = "external_fulfillment_id", nullable = false, length = 128)
    private String externalFulfillmentId;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "fulfillment_status", nullable = false)
    @Builder.Default
    private FulfillmentStatus fulfillmentStatus = FulfillmentStatus.UNKNOWN;
    
    @Column(name = "carrier", length = 64)
    private String carrier;
    
    @Column(name = "service_level", length = 64)
    private String serviceLevel;
    
    @Column(name = "ship_from_location", length = 255)
    private String shipFromLocation;
    
    @Column(name = "shipped_at")
    private LocalDateTime shippedAt;
    
    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_payload_json", columnDefinition = "JSON")
    private String rawPayloadJson;
    
    @OneToMany(mappedBy = "fulfillment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Tracking> tracking;
    
    @PrePersist
    protected void onCreate() {
        if (fulfillmentId == null) {
            fulfillmentId = UUID.randomUUID();
        }
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public enum FulfillmentStatus {
        CREATED, SHIPPED, DELIVERED, CANCELLED, FAILED, UNKNOWN
    }
}
