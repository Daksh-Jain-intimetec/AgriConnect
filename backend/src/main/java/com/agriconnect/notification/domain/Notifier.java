package com.agriconnect.notification.domain;

/**
 * What workflows call to tell people about events (FR-10.1). Notifications are written in the same transaction
 * as the change they describe, so nobody is told about something that was rolled back.
 */
public interface Notifier {

    void toUser(long userId, NotificationCategory category, String title, String body, String link);

    /** Notifies the user behind a farmer profile. */
    void toFarmer(long farmerProfileId, NotificationCategory category, String title, String body, String link);

    /** Notifies every centre manager actively assigned to the centre. */
    void toCentreManagers(long centreId, NotificationCategory category, String title, String body, String link);
}
