package com.securitydashboard.rkhunter.api.dto;

import java.util.List;

public record ScanDetailsDto(
    ScanDto scan,
    List<WarningDto> warnings) {}

