package com.securitydashboard.rkhunter.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "warning_type")
public class WarningTypeEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "warning_type_id")
  private Long warningTypeId;

  @Column(name = "code", nullable = false, unique = true)
  private String code;

  @Column(name = "title", nullable = false)
  private String title;

  @Column(name = "severity", nullable = false)
  private short severity;
}

