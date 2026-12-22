package com.agriconnect.advisor.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SlotRankingJpaRepository extends JpaRepository<SlotRankingEntity, Long> {

    List<SlotRankingEntity> findByAssessmentIdOrderByRankPositionAsc(Long assessmentId);
}
