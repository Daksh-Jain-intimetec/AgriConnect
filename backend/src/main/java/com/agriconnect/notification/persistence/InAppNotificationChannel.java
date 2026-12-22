package com.agriconnect.notification.persistence;

import com.agriconnect.notification.domain.Notification;
import com.agriconnect.notification.domain.NotificationChannel;
import com.agriconnect.notification.domain.NotificationRepository;
import org.springframework.stereotype.Component;

/** The in-app channel: a notification is a row the user sees in their notification centre. */
@Component
public class InAppNotificationChannel implements NotificationChannel {

    private final NotificationRepository notifications;

    public InAppNotificationChannel(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Override
    public void deliver(Notification notification) {
        notifications.save(notification);
    }
}
