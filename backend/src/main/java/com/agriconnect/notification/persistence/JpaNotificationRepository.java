package com.agriconnect.notification.persistence;

import com.agriconnect.notification.domain.Notification;
import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.notification.domain.NotificationRepository;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import org.springframework.stereotype.Repository;

@Repository
public class JpaNotificationRepository implements NotificationRepository {

    private final NotificationJpaRepository jpa;
    private final Clock clock;

    public JpaNotificationRepository(NotificationJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public Notification save(Notification n) {
        return toDomain(jpa.save(new NotificationEntity(n.userId(), n.category().name(), n.title(), n.body(), n.link(),
                local(n.createdAt()))));
    }

    @Override
    public Page<Notification> findForUser(long userId, boolean unreadOnly, PageRequest pageRequest) {
        var pageable = org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size());
        var page = unreadOnly
                ? jpa.findByUserIdAndReadAtIsNullOrderByCreatedAtDescIdDesc(userId, pageable)
                : jpa.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable);
        return new Page<>(page.getContent().stream().map(this::toDomain).toList(), pageRequest.page(),
                pageRequest.size(), page.getTotalElements());
    }

    @Override
    public long countUnread(long userId) {
        return jpa.countByUserIdAndReadAtIsNull(userId);
    }

    @Override
    public boolean markRead(long id, long userId, Instant now) {
        return jpa.markRead(id, userId, local(now)) == 1;
    }

    @Override
    public int markAllRead(long userId, Instant now) {
        return jpa.markAllRead(userId, local(now));
    }

    private LocalDateTime local(Instant instant) {
        return LocalDateTime.ofInstant(instant, clock.getZone());
    }

    private Notification toDomain(NotificationEntity e) {
        return new Notification(e.getId(), e.getUserId(), NotificationCategory.valueOf(e.getCategory()), e.getTitle(),
                e.getBody(), e.getLink(), e.getReadAt() == null ? null : e.getReadAt().atZone(clock.getZone()).toInstant(),
                e.getCreatedAt().atZone(clock.getZone()).toInstant());
    }
}
