package com.example.enterpriselearning.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "integration.partner-gateway")
public record IntegrationClientProperties(
        String baseUrl,
        int connectTimeoutSeconds,
        int readTimeoutSeconds,
        String registrationId
) {
}

