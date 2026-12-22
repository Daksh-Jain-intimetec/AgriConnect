package com.agriconnect.notification.domain;

/**
 * Where notifications go. This release has only the in-app channel; SMS or e-mail would be further channels
 * (requirements 13.3 keeps paid providers out of scope).
 */
public interface NotificationChannel {

    void deliver(Notification notification);
}
