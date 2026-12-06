package com.securitydashboard.rkhunter.repo;

import com.securitydashboard.rkhunter.domain.ScanEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScanRepository extends JpaRepository<ScanEntity, Long> {
  List<ScanEntity> findTop50ByOrderByStartedAtDesc();
}

