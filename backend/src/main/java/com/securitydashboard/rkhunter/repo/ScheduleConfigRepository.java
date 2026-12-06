package com.securitydashboard.rkhunter.repo;

import com.securitydashboard.rkhunter.domain.ScheduleConfigEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScheduleConfigRepository extends JpaRepository<ScheduleConfigEntity, Integer> {
}
