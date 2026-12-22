package com.agriconnect.notification.domain;

import java.time.Instant;

/**
 * One in-app alert for one user (FR-10.1). Text is plain language for the reader; it never carries passwords,
 * tokens or bank details (FR-10.6).
 */
public record Notification(Long id, long userId, NotificationCategory category, String title, String body, String link,
                           Instant readAt, Instant createdAt) {

    public static final int MAX_TITLE = 150;
    public static final int MAX_BODY = 500;
    public static final int MAX_LINK = 200;

    public static Notification compose(long userId, NotificationCategory category, String title, String body,
                                       String link, Instant now) {
        return new Notification(null, userId, category, cut(title, MAX_TITLE), cut(body, MAX_BODY),
                link == null || link.length() > MAX_LINK ? null : link, null, now);
    }

    public boolean isRead() {
        return readAt != null;
    }

    private static String cut(String text, int max) {
        String value = text == null ? "" : text.trim();
        return value.length() <= max ? value : value.substring(0, max - 1) + "…";
    }
}
