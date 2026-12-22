package com.agriconnect.advisor.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "readiness_slot_rankings")
public class SlotRankingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "assessment_id", nullable = false, updatable = false)
    private Long assessmentId;

    @Column(name = "slot_id", nullable = false, updatable = false)
    private Long slotId;

    @Column(name = "rank_position", nullable = false, updatable = false)
    private int rankPosition;

    @Column(name = "combined_score", nullable = false, updatable = false, precision = 6, scale = 2)
    private BigDecimal combinedScore;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "factor_breakdown", nullable = false, updatable = false)
    private String factorBreakdown;

    protected SlotRankingEntity() {
    }

    public SlotRankingEntity(Long assessmentId, Long slotId, int rankPosition, BigDecimal combinedScore,
                             String factorBreakdown) {
        this.assessmentId = assessmentId;
        this.slotId = slotId;
        this.rankPosition = rankPosition;
        this.combinedScore = combinedScore;
        this.factorBreakdown = factorBreakdown;
    }

    public Long getSlotId() { return slotId; }
    public int getRankPosition() { return rankPosition; }
    public BigDecimal getCombinedScore() { return combinedScore; }
    public String getFactorBreakdown() { return factorBreakdown; }
}
