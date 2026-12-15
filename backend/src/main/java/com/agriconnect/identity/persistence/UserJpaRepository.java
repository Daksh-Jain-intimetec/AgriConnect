package com.agriconnect.identity.persistence;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserJpaRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByEmail(String email);

    Optional<UserEntity> findByMobile(String mobile);

    boolean existsByEmail(String email);

    boolean existsByMobile(String mobile);

    @Query("select count(u) > 0 from UserEntity u join u.roleIds r where r = :roleId")
    boolean existsWithRoleId(@Param("roleId") short roleId);

    @Query(value = """
            select distinct u from UserEntity u left join u.roleIds r
            where (:text is null or lower(u.fullName) like :text or lower(u.email) like :text or u.mobile like :text)
              and (:roleId is null or r = :roleId)
              and (:status is null or u.status = :status)
            """,
            countQuery = """
            select count(distinct u) from UserEntity u left join u.roleIds r
            where (:text is null or lower(u.fullName) like :text or lower(u.email) like :text or u.mobile like :text)
              and (:roleId is null or r = :roleId)
              and (:status is null or u.status = :status)
            """)
    Page<UserEntity> search(@Param("text") String text, @Param("roleId") Short roleId,
                            @Param("status") String status, Pageable pageable);
}
