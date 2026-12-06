package com.securitydashboard.rkhunter.repo;

import com.securitydashboard.rkhunter.domain.WarningTypeEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WarningTypeRepository extends JpaRepository<WarningTypeEntity, Long> {
  Optional<WarningTypeEntity> findByCode(String code);
}

