package com.fxcom.logistics.dto;

import com.fxcom.logistics.model.Store;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StorePatchRequest {
    
    @Size(min = 2, message = "Store code must be at least 2 characters")
    private String code;
    
    @Size(min = 2, message = "Store name must be at least 2 characters")
    private String name;
    
    private Store.Platform platform;
    
    private String domain;
    
    private Store.StoreStatus status;
}
