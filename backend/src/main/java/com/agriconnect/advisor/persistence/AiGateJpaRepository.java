package com.agriconnect.advisor.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AiGateJpaRepository extends JpaRepository<AiGateEntity, Long> {

    @Query(value = """
            SELECT c.id, COUNT(b.id) FROM procurement_centres c
              LEFT JOIN bookings b ON b.centre_id = c.id AND b.status = 'COMPLETED'
             GROUP BY c.id""", nativeQuery = true)
    List<Object[]> completedByCentre();
}
