package com.example.enterpriselearning.notification;

import com.example.enterpriselearning.event.ApplicationStatusChangedEvent;

public interface NotificationService {

    void sendStatusChangedNotification(ApplicationStatusChangedEvent event);
}

