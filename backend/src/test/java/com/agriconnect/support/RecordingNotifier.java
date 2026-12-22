package com.agriconnect.support;

import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.notification.domain.Notifier;
import java.util.ArrayList;
import java.util.List;

/** Keeps every notification sent, so tests can check who was told what. */
public class RecordingNotifier implements Notifier {

    public final List<Sent> sent = new ArrayList<>();

    @Override
    public void toUser(long userId, NotificationCategory category, String title, String body, String link) {
        sent.add(new Sent("user", userId, category, title, body));
    }

    @Override
    public void toFarmer(long farmerProfileId, NotificationCategory category, String title, String body, String link) {
        sent.add(new Sent("farmer", farmerProfileId, category, title, body));
    }

    @Override
    public void toCentreManagers(long centreId, NotificationCategory category, String title, String body, String link) {
        sent.add(new Sent("managers", centreId, category, title, body));
    }

    public List<Sent> of(NotificationCategory category) {
        return sent.stream().filter(s -> s.category() == category).toList();
    }

    public record Sent(String audience, long target, NotificationCategory category, String title, String body) {
    }
}
