package com.agriconnect.centre.persistence;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CentreJpaRepository extends JpaRepository<CentreEntity, Long> {

    List<CentreEntity> findByActiveTrueOrderByNameAsc();

    List<CentreEntity> findByIdInOrderByNameAsc(java.util.Collection<Long> ids);

    boolean existsByCode(String code);

    @Query("""
            select c from CentreEntity c
            where (:text is null or lower(c.name) like :text or lower(c.code) like :text or lower(c.location) like :text)
              and (:district is null or lower(c.district) = :district)
              and (:active is null or c.active = :active)
            """)
    Page<CentreEntity> search(@Param("text") String text, @Param("district") String district,
                              @Param("active") Boolean active, Pageable pageable);
}
