package com.fxcom.logistics.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fxcom.logistics.model.Store;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StoreResponse {
    
    private UUID id;
    private UUID orgId;
    private String code;
    private String name;
    private Store.Platform platform;
    private String domain;
    private Store.StoreStatus status;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;
}
