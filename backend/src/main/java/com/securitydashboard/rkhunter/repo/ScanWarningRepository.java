package com.securitydashboard.rkhunter.repo;

import com.securitydashboard.rkhunter.domain.ScanWarningEntity;
import com.securitydashboard.rkhunter.domain.ScanWarningId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScanWarningRepository extends JpaRepository<ScanWarningEntity, ScanWarningId> {
  @Query("""
      select sw
      from ScanWarningEntity sw
      join fetch sw.warningType wt
      where sw.scan.scanId = :scanId
      order by wt.severity desc, wt.code asc
      """)
  List<ScanWarningEntity> findByScanIdWithType(@Param("scanId") Long scanId);
}

