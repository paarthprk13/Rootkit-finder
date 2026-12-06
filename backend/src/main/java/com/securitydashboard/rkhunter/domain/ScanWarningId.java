package com.securitydashboard.rkhunter.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@EqualsAndHashCode
@Embeddable
public class ScanWarningId implements Serializable {
  @Column(name = "scan_id")
  private Long scanId;

  @Column(name = "warning_type_id")
  private Long warningTypeId;
}

