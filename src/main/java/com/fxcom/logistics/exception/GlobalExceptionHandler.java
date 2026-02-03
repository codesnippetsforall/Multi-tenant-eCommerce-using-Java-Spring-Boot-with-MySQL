package com.fxcom.logistics.exception;

import com.fxcom.logistics.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@RestControllerAdvice
@Slf4j
@RequiredArgsConstructor
public class GlobalExceptionHandler {
    
    private final MessageSource messageSource;
    
    @Value("${app.default.locale:en}")
    private String defaultLocale;
    
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFoundException(
        ResourceNotFoundException ex, HttpServletRequest request) {
        log.error("Resource not found: {}", ex.getMessage());
        
        Locale locale = getLocale(request);
        String errorTitle = messageSource.getMessage("error.not.found", null, locale);
        
        String errorMessage;
        if (ex.hasResourceKey()) {
            // Use i18n message key if available
            errorMessage = messageSource.getMessage(ex.getResourceKey(), ex.getArgs(), locale);
        } else {
            // Fallback to direct message
            errorMessage = messageSource.getMessage("error.resource.not.found", 
                new Object[]{ex.getMessage()}, locale);
        }
        
        ErrorResponse error = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.NOT_FOUND.value())
            .error(errorTitle)
            .message(errorMessage)
            .path(request.getRequestURI())
            .build();
        
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(
        IllegalArgumentException ex, HttpServletRequest request) {
        log.error("Illegal argument: {}", ex.getMessage());
        
        Locale locale = getLocale(request);
        String errorTitle = messageSource.getMessage("error.bad.request", null, locale);
        String errorMessage = messageSource.getMessage("error.illegal.argument", 
            new Object[]{ex.getMessage()}, locale);
        
        ErrorResponse error = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.BAD_REQUEST.value())
            .error(errorTitle)
            .message(errorMessage)
            .path(request.getRequestURI())
            .build();
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }
    
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationExceptions(
        MethodArgumentNotValidException ex, HttpServletRequest request) {
        log.error("Validation error: {}", ex.getMessage());
        
        Locale locale = getLocale(request);
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        
        String errorTitle = messageSource.getMessage("error.validation.failed", null, locale);
        String errorMessage = messageSource.getMessage("error.validation.errors", 
            new Object[]{errors.toString()}, locale);
        
        ErrorResponse error = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.BAD_REQUEST.value())
            .error(errorTitle)
            .message(errorMessage)
            .path(request.getRequestURI())
            .build();
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }
    
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolationException(
        ConstraintViolationException ex, HttpServletRequest request) {
        log.error("Constraint violation: {}", ex.getMessage());
        
        Locale locale = getLocale(request);
        String errorTitle = messageSource.getMessage("error.constraint.violation", null, locale);
        String errorMessage = messageSource.getMessage("error.constraint.violation.message", 
            new Object[]{ex.getMessage()}, locale);
        
        ErrorResponse error = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.BAD_REQUEST.value())
            .error(errorTitle)
            .message(errorMessage)
            .path(request.getRequestURI())
            .build();
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }
    
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatchException(
        MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        log.error("Type mismatch: {}", ex.getMessage());
        
        Locale locale = getLocale(request);
        String errorTitle = messageSource.getMessage("error.bad.request", null, locale);
        String errorMessage = messageSource.getMessage("error.invalid.parameter.type", 
            new Object[]{ex.getName()}, locale);
        
        ErrorResponse error = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.BAD_REQUEST.value())
            .error(errorTitle)
            .message(errorMessage)
            .path(request.getRequestURI())
            .build();
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }
    
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
        Exception ex, HttpServletRequest request) {
        log.error("Unexpected error: ", ex);
        log.error("Error message: {}", ex.getMessage());
        if (ex.getCause() != null) {
            log.error("Caused by: ", ex.getCause());
        }
        
        Locale locale = getLocale(request);
        String errorTitle = messageSource.getMessage("error.internal.server.error", null, locale);
        String defaultMessage = messageSource.getMessage("error.unexpected.error", null, locale);
        String message = ex.getMessage() != null ? ex.getMessage() : defaultMessage;
        
        ErrorResponse error = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
            .error(errorTitle)
            .message(message)
            .path(request.getRequestURI())
            .build();
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
    
    /**
     * Get locale from request Accept-Language header or use default from application.properties
     */
    private Locale getLocale(HttpServletRequest request) {
        // First, try to get locale from Accept-Language header
        String acceptLanguage = request.getHeader("Accept-Language");
        if (acceptLanguage != null && !acceptLanguage.isEmpty()) {
            log.debug("Accept-Language header: {}", acceptLanguage);
            
            // Parse Accept-Language header (format: "ja" or "ja-JP" or "en" etc.)
            String[] parts = acceptLanguage.split(",")[0].trim().split("-");
            String language = parts[0].toLowerCase();
            
            if ("ja".equals(language) || "jp".equals(language)) {
                log.debug("Using Japanese locale from Accept-Language header");
                return Locale.JAPANESE;
            } else if ("en".equals(language)) {
                log.debug("Using English locale from Accept-Language header");
                return Locale.ENGLISH;
            }
        }
        
        // Try LocaleContextHolder as fallback
        try {
            Locale locale = LocaleContextHolder.getLocale();
            if (locale != null && (locale.equals(Locale.ENGLISH) || locale.equals(Locale.JAPANESE))) {
                log.debug("Using locale from LocaleContextHolder: {}", locale);
                return locale;
            }
        } catch (Exception e) {
            log.debug("Could not get locale from context: {}", e.getMessage());
        }
        
        // Final fallback: use configured default locale from application.properties
        Locale defaultLocaleObj = getDefaultLocaleFromConfig();
        log.debug("Using default locale from config: {} (app.default.locale={})", defaultLocaleObj, defaultLocale);
        return defaultLocaleObj;
    }
    
    /**
     * Get default locale from application.properties
     */
    private Locale getDefaultLocaleFromConfig() {
        if ("jp".equalsIgnoreCase(defaultLocale) || "ja".equalsIgnoreCase(defaultLocale)) {
            return Locale.JAPANESE;
        }
        return Locale.ENGLISH;
    }
}
