package com.securitydashboard.rkhunter.api.dto;

public record ScheduleConfigDto(
    boolean enabled,
    String cronExpr,
    String timezone,
    boolean emailEnabled,
    String emailTo
) {}
