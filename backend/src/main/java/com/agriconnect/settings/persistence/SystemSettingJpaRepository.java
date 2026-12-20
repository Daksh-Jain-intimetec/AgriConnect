package com.agriconnect.settings.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemSettingJpaRepository extends JpaRepository<SystemSettingEntity, String> {

    List<SystemSettingEntity> findAllByOrderByKeyAsc();
}
