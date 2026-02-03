package com.fxcom.logistics.exception;

public class ResourceNotFoundException extends RuntimeException {
    
    private final String resourceKey;
    private final Object[] args;
    
    public ResourceNotFoundException(String message) {
        super(message);
        this.resourceKey = null;
        this.args = null;
    }
    
    public ResourceNotFoundException(String message, Throwable cause) {
        super(message, cause);
        this.resourceKey = null;
        this.args = null;
    }
    
    /**
     * Constructor with message key for i18n support
     * @param resourceKey Message key from properties file
     * @param args Arguments for message formatting
     */
    public ResourceNotFoundException(String resourceKey, Object... args) {
        super(resourceKey); // Store key as message for logging
        this.resourceKey = resourceKey;
        this.args = args;
    }
    
    public String getResourceKey() {
        return resourceKey;
    }
    
    public Object[] getArgs() {
        return args;
    }
    
    public boolean hasResourceKey() {
        return resourceKey != null;
    }
}
