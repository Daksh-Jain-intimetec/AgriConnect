package com.agriconnect.notification.persistence;

import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationJpaRepository extends JpaRepository<NotificationEntity, Long> {

    Page<NotificationEntity> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);

    Page<NotificationEntity> findByUserIdAndReadAtIsNullOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);

    long countByUserIdAndReadAtIsNull(Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE notifications SET read_at = COALESCE(read_at, :now) WHERE id = :id AND user_id = :userId",
            nativeQuery = true)
    int markRead(@Param("id") long id, @Param("userId") long userId, @Param("now") LocalDateTime now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE notifications SET read_at = :now WHERE user_id = :userId AND read_at IS NULL",
            nativeQuery = true)
    int markAllRead(@Param("userId") long userId, @Param("now") LocalDateTime now);
}
