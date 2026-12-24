package com.agriconnect.location.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StateJpaRepository extends JpaRepository<StateEntity, Long> {
    List<StateEntity> findAllByOrderByNameAsc();

    List<StateEntity> findByActiveTrueOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
