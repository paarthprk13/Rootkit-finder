package com.securitydashboard.rkhunter.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "scan")
public class ScanEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "scan_id")
  private Long scanId;

  @Column(name = "started_at", nullable = false)
  private Instant startedAt;

  @Column(name = "finished_at")
  private Instant finishedAt;

  @Column(name = "duration_ms")
  private Long durationMs;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private ScanStatus status;

  @Column(name = "total_files_checked")
  private Integer totalFilesChecked;

  @Column(name = "exit_code")
  private Integer exitCode;

  @Column(name = "command", nullable = false)
  private String command;

  @Column(name = "host_name")
  private String hostName;

  @Column(name = "stdout", columnDefinition = "text")
  private String stdout;

  @Column(name = "stderr", columnDefinition = "text")
  private String stderr;
}

