package com.securitydashboard.rkhunter.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "scan_warning")
public class ScanWarningEntity {
  @EmbeddedId
  private ScanWarningId id = new ScanWarningId();

  @MapsId("scanId")
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "scan_id", nullable = false)
  private ScanEntity scan;

  @MapsId("warningTypeId")
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "warning_type_id", nullable = false)
  private WarningTypeEntity warningType;

  @Column(name = "occurrences", nullable = false)
  private int occurrences = 1;

  @Column(name = "sample_line")
  private String sampleLine;
}

