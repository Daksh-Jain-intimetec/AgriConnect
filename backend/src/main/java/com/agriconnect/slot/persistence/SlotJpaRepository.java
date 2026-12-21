package com.agriconnect.slot.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SlotJpaRepository extends JpaRepository<SlotEntity, Long> {

    @Query("""
            select s from SlotEntity s
            where s.centreId = :centreId and (:cropId is null or s.cropId = :cropId)
              and s.slotDate between :fromDate and :toDate
            order by s.slotDate, s.startTime, s.cropId""")
    List<SlotEntity> findForCentre(@Param("centreId") Long centreId, @Param("cropId") Long cropId,
                                   @Param("fromDate") LocalDate from, @Param("toDate") LocalDate to);

    @Query("""
            select s from SlotEntity s
            where s.centreId in :centreIds and s.cropId = :cropId and s.status = 'OPEN'
              and s.slotDate between :fromDate and :toDate
            order by s.slotDate, s.startTime""")
    List<SlotEntity> findOpen(@Param("centreIds") Collection<Long> centreIds, @Param("cropId") Long cropId,
                              @Param("fromDate") LocalDate from, @Param("toDate") LocalDate to);

    boolean existsByCentreIdAndCropIdAndSlotDateAndStartTime(Long centreId, Long cropId, LocalDate slotDate,
                                                             LocalTime startTime);

    // Each update re-checks its condition inside the database, so two requests can never both succeed
    // against the same remaining capacity (FR-4.5, FR-4.6).
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE procurement_slots
               SET reserved_qty = reserved_qty + :qty, updated_at = :now, version = version + 1
             WHERE id = :id AND status = 'OPEN' AND reserved_qty + :qty <= capacity_qty""", nativeQuery = true)
    int reserve(@Param("id") long id, @Param("qty") BigDecimal qty, @Param("now") LocalDateTime now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE procurement_slots
               SET reserved_qty = GREATEST(reserved_qty - :qty, 0), updated_at = :now, version = version + 1
             WHERE id = :id""", nativeQuery = true)
    int release(@Param("id") long id, @Param("qty") BigDecimal qty, @Param("now") LocalDateTime now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE procurement_slots
               SET capacity_qty = :capacity, updated_at = :now, version = version + 1
             WHERE id = :id AND status <> 'INACTIVE' AND reserved_qty <= :capacity""", nativeQuery = true)
    int changeCapacity(@Param("id") long id, @Param("capacity") BigDecimal capacity, @Param("now") LocalDateTime now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE procurement_slots
               SET status = :toStatus, updated_at = :now, version = version + 1
             WHERE id = :id AND status = :fromStatus
               AND (:toStatus <> 'INACTIVE' OR reserved_qty = 0)""", nativeQuery = true)
    int changeStatus(@Param("id") long id, @Param("fromStatus") String from, @Param("toStatus") String to,
                     @Param("now") LocalDateTime now);
}
