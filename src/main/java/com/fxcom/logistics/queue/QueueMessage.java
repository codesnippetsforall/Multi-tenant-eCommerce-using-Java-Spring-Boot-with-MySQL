package com.fxcom.logistics.queue;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Generic queue message structure for external systems
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueueMessage {
    
    /**
     * Event type: ORDER_CREATED, ORDER_UPDATED, FULFILLMENT_CREATED, etc.
     */
    private String eventType;
    
    /**
     * Timestamp when the event occurred
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime timestamp;
    
    /**
     * Organization/Tenant ID - serialized as string
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private UUID organizationId;
    
    /**
     * Store/Website ID (optional) - serialized as string
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private UUID storeId;
    
    /**
     * Entity ID (Order ID, Fulfillment ID, etc.) - serialized as string
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private UUID entityId;
    
    /**
     * External identifier (e.g., externalOrderId)
     */
    private String externalId;
    
    /**
     * Event payload - contains the actual data
     * All values should be JSON-serializable (String, Number, Boolean, null)
     */
    private Map<String, Object> payload;
    
    /**
     * Version of the message format (for future compatibility)
     */
    @Builder.Default
    private String version = "1.0";
}
