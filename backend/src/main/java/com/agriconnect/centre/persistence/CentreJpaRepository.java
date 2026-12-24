package com.agriconnect.centre.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CentreJpaRepository extends JpaRepository<CentreEntity, Long> {

    List<CentreEntity> findByActiveTrueOrderByNameAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CentreEntity c where c.id = :id")
    Optional<CentreEntity> lockById(@Param("id") Long id);

    List<CentreEntity> findByIdInOrderByNameAsc(java.util.Collection<Long> ids);

    boolean existsByCode(String code);

    @Query("""
            select c from CentreEntity c
            where (:text is null or lower(c.name) like :text or lower(c.code) like :text or lower(c.address) like :text)
              and (:districtId is null or c.district.id = :districtId)
              and (:active is null or c.active = :active)
            """)
    Page<CentreEntity> search(@Param("text") String text, @Param("districtId") Long districtId,
                              @Param("active") Boolean active, Pageable pageable);
}
