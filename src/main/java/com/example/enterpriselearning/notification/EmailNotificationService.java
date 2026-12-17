package com.example.enterpriselearning.notification;

import com.example.enterpriselearning.config.FeatureFlagsProperties;
import com.example.enterpriselearning.event.ApplicationStatusChangedEvent;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailNotificationService implements NotificationService {

    private static final String STATUS_TEMPLATE = "Application {{reference}} is now {{status}}. Reason: {{reason}}";

    private final FeatureFlagsProperties featureFlagsProperties;
    private final TemplateRenderer templateRenderer;

    @Override
    @Retry(name = "notifications", fallbackMethod = "fallbackSend")
    public void sendStatusChangedNotification(ApplicationStatusChangedEvent event) {
        if (!featureFlagsProperties.notificationsEnabled()) {
            log.info("Notification skipped for {} because feature flag is disabled", event.referenceNumber());
            return;
        }

        String rendered = templateRenderer.render(STATUS_TEMPLATE, Map.of(
                "reference", event.referenceNumber(),
                "status", event.status().name(),
                "reason", event.reason() == null ? "N/A" : event.reason()
        ));

        log.info("Sending email notification to={} payload={}", event.recipientEmail(), rendered);
    }

    public void fallbackSend(ApplicationStatusChangedEvent event, Throwable throwable) {
        log.error("Failed to send notification for applicationId={} after retries", event.applicationId(), throwable);
    }
}

