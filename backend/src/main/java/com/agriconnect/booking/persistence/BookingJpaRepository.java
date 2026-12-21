package com.agriconnect.booking.persistence;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingJpaRepository extends JpaRepository<BookingEntity, Long> {

    Optional<BookingEntity> findByReference(String reference);

    boolean existsByReference(String reference);

    boolean existsByFarmerIdAndSlotIdAndStatusIn(Long farmerId, Long slotId, List<String> statuses);

    @Query("""
            select b from BookingEntity b
            where b.farmerId = :farmerId and (:status is null or b.status = :status)
            order by b.slotDate desc, b.createdAt desc""")
    Page<BookingEntity> findByFarmer(@Param("farmerId") Long farmerId, @Param("status") String status,
                                     Pageable pageable);

    @Query("""
            select b from BookingEntity b
            where b.centreId = :centreId
              and (:slotDate is null or b.slotDate = :slotDate)
              and (:status is null or b.status = :status)
              and (:text is null or b.reference = :reference or exists (
                    select 1 from FarmerProfileEntity f, UserEntity u
                    where f.id = b.farmerId and u.id = f.userId
                      and (lower(u.fullName) like :text or u.mobile like :text)))
            order by b.slotDate desc, b.createdAt asc""")
    Page<BookingEntity> search(@Param("centreId") Long centreId, @Param("slotDate") LocalDate slotDate,
                               @Param("status") String status, @Param("text") String text,
                               @Param("reference") String reference, Pageable pageable);

    @Query("""
            select b.status, count(b) from BookingEntity b
            where b.centreId = :centreId and b.slotDate = :slotDate
            group by b.status""")
    List<Object[]> countByStatus(@Param("centreId") Long centreId, @Param("slotDate") LocalDate slotDate);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE bookings SET status = :toStatus, updated_at = :now, version = version + 1
             WHERE id = :id AND status = :fromStatus""", nativeQuery = true)
    int changeStatus(@Param("id") long id, @Param("fromStatus") String from, @Param("toStatus") String to,
                     @Param("now") LocalDateTime now);
}
