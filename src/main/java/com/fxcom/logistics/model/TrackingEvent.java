package com.fxcom.logistics.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "tracking_events", indexes = {
    @Index(name = "uk_event_hash", columnList = "tenant_id,event_hash", unique = true),
    @Index(name = "idx_events_tenant_tracking_time", columnList = "tenant_id,tracking_id,event_time")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrackingEvent {
    
    @Id
    @Column(name = "tracking_event_id", columnDefinition = "BINARY(16)")
    @Convert(converter = com.fxcom.logistics.converter.UuidBinaryConverter.class)
    private UUID trackingEventId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false, foreignKey = @ForeignKey(name = "fk_events_tenant"))
    private Tenant tenant;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tracking_id", nullable = false, foreignKey = @ForeignKey(name = "fk_events_tracking"))
    private Tracking tracking;
    
    @Column(name = "event_time", nullable = false)
    private LocalDateTime eventTime;
    
    @Column(name = "event_code", nullable = false, length = 64)
    private String eventCode;
    
    @Column(name = "event_description", length = 512)
    private String eventDescription;
    
    @Column(name = "event_city", length = 128)
    private String eventCity;
    
    @Column(name = "event_state", length = 128)
    private String eventState;
    
    @Column(name = "event_country", length = 128)
    private String eventCountry;
    
    @Column(name = "event_zip", length = 32)
    private String eventZip;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false)
    @Builder.Default
    private EventSource source = EventSource.OTHER;
    
    @Column(name = "event_hash", nullable = false, length = 64, unique = true)
    private String eventHash;
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        if (trackingEventId == null) {
            trackingEventId = UUID.randomUUID();
        }
        createdAt = LocalDateTime.now();
    }
    
    public enum EventSource {
        CARRIER, SHOPIFY, FENIX, OTHER
    }
}
