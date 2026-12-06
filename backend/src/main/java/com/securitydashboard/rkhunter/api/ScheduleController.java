package com.securitydashboard.rkhunter.api;

import com.securitydashboard.rkhunter.api.dto.ScheduleConfigDto;
import com.securitydashboard.rkhunter.domain.ScheduleConfigEntity;
import com.securitydashboard.rkhunter.repo.ScheduleConfigRepository;
import com.securitydashboard.rkhunter.service.ScheduledScanJob;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/schedule")
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:5174"})
public class ScheduleController {
  private final ScheduleConfigRepository scheduleConfigRepository;
  private final ScheduledScanJob scheduledScanJob;

  @GetMapping
  public ScheduleConfigDto getSchedule() {
    ScheduleConfigEntity config = getOrCreateConfig();
    return toDto(config);
  }

  @PutMapping
  public ScheduleConfigDto updateSchedule(@RequestBody ScheduleConfigDto dto) {
    ScheduleConfigEntity config = getOrCreateConfig();
    config.setEnabled(dto.enabled());
    config.setCronExpr(dto.cronExpr());
    config.setTimezone(dto.timezone() != null ? dto.timezone() : "Asia/Kolkata");
    config.setEmailEnabled(dto.emailEnabled());
    config.setEmailTo(dto.emailTo());
    config.setUpdatedAt(Instant.now());
    scheduleConfigRepository.save(config);

    scheduledScanJob.reschedule();
    return toDto(config);
  }

  private ScheduleConfigEntity getOrCreateConfig() {
    return scheduleConfigRepository.findAll().stream().findFirst()
        .orElseGet(() -> {
          ScheduleConfigEntity c = new ScheduleConfigEntity();
          c.setEnabled(true);
          c.setCronExpr("0 59 11 * * *");
          c.setTimezone("Asia/Kolkata");
          c.setEmailEnabled(false);
          c.setUpdatedAt(Instant.now());
          return scheduleConfigRepository.save(c);
        });
  }

  private ScheduleConfigDto toDto(ScheduleConfigEntity e) {
    return new ScheduleConfigDto(
        e.getEnabled(),
        e.getCronExpr(),
        e.getTimezone(),
        e.getEmailEnabled(),
        e.getEmailTo()
    );
  }
}
