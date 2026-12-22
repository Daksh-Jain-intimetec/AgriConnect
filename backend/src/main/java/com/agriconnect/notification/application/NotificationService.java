package com.agriconnect.notification.application;

import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.StaffAssignment;
import com.agriconnect.identity.domain.StaffAssignmentRepository;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.notification.domain.Notification;
import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.notification.domain.NotificationChannel;
import com.agriconnect.notification.domain.NotificationRepository;
import com.agriconnect.notification.domain.Notifier;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.time.Clock;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates notifications for workflows and serves each user's own notification centre (FR-10.1, FR-10.2). */
@Service
public class NotificationService implements Notifier {

    private final NotificationChannel channel;
    private final NotificationRepository notifications;
    private final FarmerProfileRepository farmers;
    private final StaffAssignmentRepository assignments;
    private final UserRepository users;
    private final Clock clock;

    public NotificationService(NotificationChannel channel, NotificationRepository notifications,
                               FarmerProfileRepository farmers, StaffAssignmentRepository assignments,
                               UserRepository users, Clock clock) {
        this.channel = channel;
        this.notifications = notifications;
        this.farmers = farmers;
        this.assignments = assignments;
        this.users = users;
        this.clock = clock;
    }

    @Override
    public void toUser(long userId, NotificationCategory category, String title, String body, String link) {
        channel.deliver(Notification.compose(userId, category, title, body, link, clock.instant()));
    }

    @Override
    public void toFarmer(long farmerProfileId, NotificationCategory category, String title, String body, String link) {
        farmers.findById(farmerProfileId)
                .ifPresent(profile -> toUser(profile.userId(), category, title, body, link));
    }

    @Override
    public void toCentreManagers(long centreId, NotificationCategory category, String title, String body, String link) {
        var userIds = assignments.activeAtCentre(centreId).stream().map(StaffAssignment::userId)
                .collect(Collectors.toSet());
        users.findByIds(userIds).stream()
                .filter(UserAccount::isActive)
                .filter(u -> u.hasRole(Role.CENTRE_MANAGER))
                .forEach(u -> toUser(u.id(), category, title, body, link));
    }

    @Transactional(readOnly = true)
    public Page<Notification> mine(AuthenticatedUser user, boolean unreadOnly, PageRequest pageRequest) {
        return notifications.findForUser(user.userId(), unreadOnly, pageRequest);
    }

    @Transactional(readOnly = true)
    public long unreadCount(AuthenticatedUser user) {
        return notifications.countUnread(user.userId());
    }

    /** A user can only mark their own notifications; anyone else's look missing. */
    @Transactional
    public void markRead(AuthenticatedUser user, long notificationId) {
        if (!notifications.markRead(notificationId, user.userId(), clock.instant())) {
            throw new NotFoundException("Notification", notificationId);
        }
    }

    @Transactional
    public int markAllRead(AuthenticatedUser user) {
        return notifications.markAllRead(user.userId(), clock.instant());
    }
}
