package com.agriconnect.notification.domain;

import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.time.Instant;

public interface NotificationRepository {

    Notification save(Notification notification);

    Page<Notification> findForUser(long userId, boolean unreadOnly, PageRequest pageRequest);

    long countUnread(long userId);

    /** Marks one of the user's own notifications read; false if it is not theirs. */
    boolean markRead(long id, long userId, Instant now);

    int markAllRead(long userId, Instant now);
}
