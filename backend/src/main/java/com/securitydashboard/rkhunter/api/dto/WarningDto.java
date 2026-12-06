package com.securitydashboard.rkhunter.api.dto;

public record WarningDto(
    String code,
    String title,
    short severity,
    int occurrences,
    String sampleLine) {}

