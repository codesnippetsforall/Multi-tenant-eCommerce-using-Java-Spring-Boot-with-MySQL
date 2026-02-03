package com.fxcom.logistics.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "tracking", indexes = {
    @Index(name = "uk_tracking_number", columnList = "tenant_id,tracking_number", unique = true),
    @Index(name = "idx_tracking_tenant_fulfillment", columnList = "tenant_id,fulfillment_id"),
    @Index(name = "idx_tracking_tenant_status", columnList = "tenant_id,tracking_status")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tracking {
    
    @Id
    @Column(name = "tracking_id", columnDefinition = "BINARY(16)")
    @Convert(converter = com.fxcom.logistics.converter.UuidBinaryConverter.class)
    private UUID trackingId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false, foreignKey = @ForeignKey(name = "fk_tracking_tenant"))
    private Tenant tenant;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fulfillment_id", nullable = false, foreignKey = @ForeignKey(name = "fk_tracking_fulfillment"))
    private Fulfillment fulfillment;
    
    @Column(name = "tracking_number", nullable = false, length = 128)
    private String trackingNumber;
    
    @Column(name = "tracking_url", length = 1024)
    private String trackingUrl;
    
    @Column(name = "carrier", length = 64)
    private String carrier;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "tracking_status", nullable = false)
    @Builder.Default
    private TrackingStatus trackingStatus = TrackingStatus.UNKNOWN;
    
    @Column(name = "is_primary", nullable = false)
    @Builder.Default
    private Boolean isPrimary = false;
    
    @Column(name = "last_event_at")
    private LocalDateTime lastEventAt;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @OneToMany(mappedBy = "tracking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TrackingEvent> trackingEvents;
    
    @PrePersist
    protected void onCreate() {
        if (trackingId == null) {
            trackingId = UUID.randomUUID();
        }
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public enum TrackingStatus {
        LABEL_CREATED, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, EXCEPTION, UNKNOWN
    }
}
