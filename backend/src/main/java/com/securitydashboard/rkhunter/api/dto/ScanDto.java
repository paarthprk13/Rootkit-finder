package com.securitydashboard.rkhunter.api.dto;

import com.securitydashboard.rkhunter.domain.ScanStatus;
import java.time.Instant;

public record ScanDto(
    Long scanId,
    Instant startedAt,
    Instant finishedAt,
    Long durationMs,
    Integer totalFilesChecked,
    ScanStatus status) {}

