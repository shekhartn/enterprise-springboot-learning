package com.example.enterpriselearning.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "features")
public record FeatureFlagsProperties(
        boolean applicationSubmissionEnabled,
        boolean notificationsEnabled,
        boolean partnerExternalSyncEnabled
) {
}

