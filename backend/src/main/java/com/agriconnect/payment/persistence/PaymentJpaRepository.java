package com.agriconnect.payment.persistence;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentJpaRepository extends JpaRepository<PaymentEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PaymentEntity p WHERE p.id = :id")
    Optional<PaymentEntity> lockById(@Param("id") long id);

    Optional<PaymentEntity> findByProcurementId(Long procurementId);

    List<PaymentEntity> findByProcurementIdIn(Collection<Long> procurementIds);

    boolean existsByReference(String reference);

    @Query("""
            SELECT p FROM PaymentEntity p
             WHERE (:centreId IS NULL OR p.centreId = :centreId)
               AND (:farmerId IS NULL OR p.farmerId = :farmerId)
               AND (:status IS NULL OR p.status = :status)
             ORDER BY p.createdAt DESC, p.id DESC""")
    Page<PaymentEntity> search(@Param("centreId") Long centreId, @Param("farmerId") Long farmerId,
                               @Param("status") String status, Pageable pageable);

    @Query("""
            SELECT p.status, COUNT(p), COALESCE(SUM(p.amount), 0) FROM PaymentEntity p
             WHERE (:centreId IS NULL OR p.centreId = :centreId)
             GROUP BY p.status""")
    List<Object[]> totals(@Param("centreId") Long centreId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE payments
               SET status = :toStatus, attempt_count = :attempts, transaction_ref = :txRef,
                   updated_at = :now, completed_at = :completedAt, version = version + 1
             WHERE id = :id AND status = :fromStatus""", nativeQuery = true)
    int changeStatus(@Param("id") long id, @Param("fromStatus") String from, @Param("toStatus") String to,
                     @Param("attempts") int attempts, @Param("txRef") String transactionRef,
                     @Param("now") LocalDateTime now, @Param("completedAt") LocalDateTime completedAt);
}
