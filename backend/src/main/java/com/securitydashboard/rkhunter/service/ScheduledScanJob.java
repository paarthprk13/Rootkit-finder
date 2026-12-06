package com.securitydashboard.rkhunter.service;

import com.securitydashboard.rkhunter.domain.ScanEntity;
import com.securitydashboard.rkhunter.domain.ScheduleConfigEntity;
import com.securitydashboard.rkhunter.repo.ScheduleConfigRepository;
import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.time.ZoneId;
import java.util.TimeZone;
import java.util.concurrent.ScheduledFuture;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ScheduledScanJob {
  private final TaskScheduler taskScheduler;
  private final ScanService scanService;
  private final EmailService emailService;
  private final ScheduleConfigRepository scheduleConfigRepository;

  private ScheduledFuture<?> scheduledTask;

  @PostConstruct
  public void init() {
    reschedule();
  }

  public synchronized void reschedule() {
    // Cancel existing task
    if (scheduledTask != null && !scheduledTask.isCancelled()) {
      scheduledTask.cancel(false);
      scheduledTask = null;
      log.info("Cancelled previous scheduled scan task");
    }

    ScheduleConfigEntity config = getOrCreateConfig();
    if (!Boolean.TRUE.equals(config.getEnabled())) {
      log.info("Scheduled scan is disabled");
      return;
    }

    try {
      CronTrigger trigger = new CronTrigger(config.getCronExpr(),
          TimeZone.getTimeZone(ZoneId.of(config.getTimezone())));

      scheduledTask = taskScheduler.schedule(() -> executeScheduledScan(config), trigger);
      log.info("Scheduled scan registered: cron='{}' timezone='{}' email={}",
          config.getCronExpr(), config.getTimezone(),
          config.getEmailEnabled() ? config.getEmailTo() : "disabled");
    } catch (Exception e) {
      log.error("Failed to register scheduled scan: {}", e.getMessage(), e);
    }
  }

  private void executeScheduledScan(ScheduleConfigEntity config) {
    log.info("Executing scheduled rkhunter scan...");
    try {
      ScanEntity scan = scanService.runCronScan();
      log.info("Scheduled scan #{} completed with status: {}", scan.getScanId(), scan.getStatus());

      // Re-read config to get latest email settings
      ScheduleConfigEntity latestConfig = getOrCreateConfig();
      if (Boolean.TRUE.equals(latestConfig.getEmailEnabled())
          && latestConfig.getEmailTo() != null
          && !latestConfig.getEmailTo().isBlank()) {
        emailService.sendScanReport(scan, latestConfig.getEmailTo());
      }
    } catch (Exception e) {
      log.error("Scheduled scan failed: {}", e.getMessage(), e);
    }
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
}
