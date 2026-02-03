package com.fxcom.logistics.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.Arrays;
import java.util.Locale;

@Configuration
public class MessageSourceConfig {
    
    @Value("${app.default.locale:en}")
    private String defaultLocale;
    
    /**
     * Configure MessageSource for i18n support
     * Supports English (en) and Japanese (jp)
     */
    @Bean
    public MessageSource messageSource() {
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasename("classpath:messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setCacheSeconds(3600); // Cache for 1 hour
        messageSource.setFallbackToSystemLocale(false);
        messageSource.setDefaultLocale(getDefaultLocale());
        return messageSource;
    }
    
    /**
     * LocaleResolver that supports Accept-Language header
     * Falls back to default locale from application.properties if header not present
     */
    @Bean
    public LocaleResolver localeResolver() {
        CustomAcceptHeaderLocaleResolver localeResolver = new CustomAcceptHeaderLocaleResolver(getDefaultLocale());
        localeResolver.setSupportedLocales(Arrays.asList(
            Locale.ENGLISH,
            Locale.JAPANESE
        ));
        localeResolver.setDefaultLocale(getDefaultLocale());
        return localeResolver;
    }
    
    /**
     * Custom LocaleResolver that properly uses configured default locale
     */
    private static class CustomAcceptHeaderLocaleResolver extends AcceptHeaderLocaleResolver {
        private final Locale configuredDefaultLocale;
        
        public CustomAcceptHeaderLocaleResolver(Locale configuredDefaultLocale) {
            this.configuredDefaultLocale = configuredDefaultLocale;
        }
        
        @Override
        public Locale resolveLocale(jakarta.servlet.http.HttpServletRequest request) {
            // Try to resolve from Accept-Language header first
            Locale locale = super.resolveLocale(request);
            
            // If resolved locale is not one of our supported locales, use configured default
            if (!locale.equals(Locale.ENGLISH) && !locale.equals(Locale.JAPANESE)) {
                return configuredDefaultLocale;
            }
            
            return locale;
        }
    }
    
    /**
     * Get default locale from application.properties
     */
    private Locale getDefaultLocale() {
        if ("jp".equalsIgnoreCase(defaultLocale) || "ja".equalsIgnoreCase(defaultLocale)) {
            return Locale.JAPANESE;
        }
        return Locale.ENGLISH;
    }
}
