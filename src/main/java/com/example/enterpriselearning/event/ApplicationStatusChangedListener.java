package com.example.enterpriselearning.event;

import com.example.enterpriselearning.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class ApplicationStatusChangedListener {

    private final NotificationService notificationService;

    @Async("applicationTaskExecutor")
    @EventListener
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatusChanged(ApplicationStatusChangedEvent event) {
        log.info("Handling application status changed event appId={} status={}", event.applicationId(), event.status());
        notificationService.sendStatusChangedNotification(event);
    }
}

