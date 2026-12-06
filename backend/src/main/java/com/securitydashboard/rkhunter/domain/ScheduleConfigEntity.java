package com.securitydashboard.rkhunter.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "schedule_config")
public class ScheduleConfigEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "config_id")
  private Integer configId;

  @Column(name = "enabled", nullable = false)
  private Boolean enabled = true;

  @Column(name = "cron_expr", nullable = false)
  private String cronExpr = "0 59 11 * * *";

  @Column(name = "timezone", nullable = false)
  private String timezone = "Asia/Kolkata";

  @Column(name = "email_enabled", nullable = false)
  private Boolean emailEnabled = false;

  @Column(name = "email_to")
  private String emailTo;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();
}
