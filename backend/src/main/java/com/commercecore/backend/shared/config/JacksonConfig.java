package com.commercecore.backend.shared.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {

    @Bean
    public ObjectMapper objectMapper() {
        // Spring Boot will automatically customize this with default settings,
        // but defining the bean explicitly guarantees it is available for injection.
        return new ObjectMapper();
    }
}