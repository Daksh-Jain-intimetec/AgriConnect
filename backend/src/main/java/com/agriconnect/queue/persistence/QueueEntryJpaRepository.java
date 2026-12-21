package com.agriconnect.queue.persistence;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QueueEntryJpaRepository extends JpaRepository<QueueEntryEntity, Long> {

    Optional<QueueEntryEntity> findByBookingId(Long bookingId);

    List<QueueEntryEntity> findByBookingIdIn(Collection<Long> bookingIds);

    List<QueueEntryEntity> findByCentreIdAndQueueDateOrderByQueueNumberAsc(Long centreId, LocalDate queueDate);

    // SKIP LOCKED lets officers calling at the same moment each take a different waiting token.
    @Query(value = """
            SELECT * FROM queue_entries
             WHERE centre_id = :centreId AND queue_date = :day AND status = 'WAITING'
             ORDER BY queue_number LIMIT 1 FOR UPDATE SKIP LOCKED""", nativeQuery = true)
    Optional<QueueEntryEntity> lockNextWaiting(@Param("centreId") Long centreId, @Param("day") LocalDate day);

    // A locking read, so it sees numbers committed after this transaction's snapshot was taken.
    @Query(value = """
            SELECT COALESCE(MAX(queue_number), 0) FROM queue_entries
             WHERE centre_id = :centreId AND queue_date = :day FOR UPDATE""", nativeQuery = true)
    int maxNumber(@Param("centreId") Long centreId, @Param("day") LocalDate day);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE queue_entries
               SET status = :toStatus, called_at = :calledAt, called_by = :calledBy,
                   service_started_at = :startedAt, completed_at = :completedAt, no_show_reason = :reason,
                   version = version + 1
             WHERE id = :id AND status = :fromStatus""", nativeQuery = true)
    int changeStatus(@Param("id") long id, @Param("fromStatus") String from, @Param("toStatus") String to,
                     @Param("calledAt") LocalDateTime calledAt, @Param("calledBy") Long calledBy,
                     @Param("startedAt") LocalDateTime startedAt, @Param("completedAt") LocalDateTime completedAt,
                     @Param("reason") String reason);
}
