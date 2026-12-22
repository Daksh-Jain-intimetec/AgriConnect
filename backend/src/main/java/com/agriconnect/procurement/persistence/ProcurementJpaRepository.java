package com.agriconnect.procurement.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcurementJpaRepository extends JpaRepository<ProcurementEntity, Long> {

    Optional<ProcurementEntity> findByBookingId(Long bookingId);

    List<ProcurementEntity> findByBookingIdIn(Collection<Long> bookingIds);

    @Query("""
            SELECT p FROM ProcurementEntity p
             WHERE (:centreId IS NULL OR p.centreId = :centreId)
               AND (:farmerId IS NULL OR p.farmerId = :farmerId)
               AND (:status IS NULL OR p.status = :status)
             ORDER BY p.createdAt DESC, p.id DESC""")
    Page<ProcurementEntity> search(@Param("centreId") Long centreId, @Param("farmerId") Long farmerId,
                                   @Param("status") String status, Pageable pageable);

    @Query(value = """
            SELECT b.id FROM bookings b
              JOIN inspections i ON i.booking_id = b.id
              LEFT JOIN procurements p ON p.booking_id = b.id
             WHERE b.centre_id = :centreId AND b.status = 'INSPECTED' AND p.id IS NULL
               AND i.decision IN ('ACCEPTED', 'PARTIALLY_ACCEPTED')
             ORDER BY i.inspected_at, b.id""",
            countQuery = """
            SELECT COUNT(*) FROM bookings b
              JOIN inspections i ON i.booking_id = b.id
              LEFT JOIN procurements p ON p.booking_id = b.id
             WHERE b.centre_id = :centreId AND b.status = 'INSPECTED' AND p.id IS NULL
               AND i.decision IN ('ACCEPTED', 'PARTIALLY_ACCEPTED')""",
            nativeQuery = true)
    Page<Long> awaiting(@Param("centreId") long centreId, Pageable pageable);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE procurements
               SET status = :toStatus, approved_qty = :qty, rate_per_unit = :rate, rate_config_id = :rateId,
                   gross_amount = :gross, deduction_amount = :deductions, deduction_detail = CAST(:detail AS JSON),
                   net_amount = :net, adjustment_reason = :adjustment, procurement_date = :day,
                   approved_by = :decidedBy, approved_at = :decidedAt, decision_reason = :reason,
                   updated_at = :decidedAt, version = version + 1
             WHERE id = :id AND status = :fromStatus""", nativeQuery = true)
    int decide(@Param("id") long id, @Param("fromStatus") String from, @Param("toStatus") String to,
               @Param("qty") BigDecimal qty, @Param("rate") BigDecimal rate, @Param("rateId") long rateId,
               @Param("gross") BigDecimal gross, @Param("deductions") BigDecimal deductions,
               @Param("detail") String detail, @Param("net") BigDecimal net, @Param("adjustment") String adjustment,
               @Param("day") LocalDate day, @Param("decidedBy") Long decidedBy,
               @Param("decidedAt") LocalDateTime decidedAt, @Param("reason") String reason);
}
