package com.agriconnect.advisor.persistence;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RuleSetJpaRepository extends JpaRepository<RuleSetEntity, Long> {

    Optional<RuleSetEntity> findByCropIdAndActiveTrue(Long cropId);

    List<RuleSetEntity> findByCropIdOrderByVersionNumberDesc(Long cropId);

    @Query("SELECT COALESCE(MAX(r.versionNumber), 0) FROM RuleSetEntity r WHERE r.cropId = :cropId")
    int maxVersion(@Param("cropId") Long cropId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE readiness_rule_sets SET active = FALSE WHERE crop_id = :cropId AND active", nativeQuery = true)
    int deactivateCrop(@Param("cropId") long cropId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE readiness_rule_sets SET active = TRUE, activated_at = :now WHERE id = :id", nativeQuery = true)
    int activate(@Param("id") long id, @Param("now") LocalDateTime now);
}
