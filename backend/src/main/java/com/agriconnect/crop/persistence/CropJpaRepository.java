package com.agriconnect.crop.persistence;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CropJpaRepository extends JpaRepository<CropEntity, Long> {

    List<CropEntity> findByActiveTrueOrderByNameAsc();

    List<CropEntity> findAllByOrderByNameAsc();

    boolean existsByCode(String code);

    @Query("""
            select c from CropEntity c
            where (:text is null or lower(c.name) like :text or lower(c.code) like :text)
              and (:active is null or c.active = :active)
            """)
    Page<CropEntity> search(@Param("text") String text, @Param("active") Boolean active, Pageable pageable);
}
