package com.agriconnect.notification.web;

import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.notification.application.NotificationService;
import com.agriconnect.notification.domain.Notification;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.web.PageResponse;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Each user's own notification centre. The user is always taken from the token. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notifications;
    private final CurrentUserProvider currentUser;

    public NotificationController(NotificationService notifications, CurrentUserProvider currentUser) {
        this.notifications = notifications;
        this.currentUser = currentUser;
    }

    @GetMapping("/my")
    public PageResponse<NotificationView> mine(@RequestParam(required = false) Boolean unreadOnly,
                                               @RequestParam(required = false) Integer page,
                                               @RequestParam(required = false) Integer size) {
        return PageResponse.from(notifications.mine(currentUser.current(), Boolean.TRUE.equals(unreadOnly),
                PageRequest.of(page, size)).map(NotificationView::from));
    }

    @GetMapping("/unread-count")
    public UnreadCount unreadCount() {
        return new UnreadCount(notifications.unreadCount(currentUser.current()));
    }

    @PostMapping("/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@PathVariable long notificationId) {
        notifications.markRead(currentUser.current(), notificationId);
    }

    @PostMapping("/read-all")
    public MarkedRead markAllRead() {
        return new MarkedRead(notifications.markAllRead(currentUser.current()));
    }

    public record NotificationView(long id, String category, String title, String body, String link, boolean read,
                                   Instant createdAt) {
        static NotificationView from(Notification n) {
            return new NotificationView(n.id(), n.category().name(), n.title(), n.body(), n.link(), n.isRead(),
                    n.createdAt());
        }
    }

    public record UnreadCount(long unread) {
    }

    public record MarkedRead(int marked) {
    }
}
