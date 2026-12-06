package com.securitydashboard.rkhunter.api;

import com.securitydashboard.rkhunter.api.dto.ScanDetailsDto;
import com.securitydashboard.rkhunter.api.dto.ScanDto;
import com.securitydashboard.rkhunter.api.dto.WarningDto;
import com.securitydashboard.rkhunter.domain.ScanEntity;
import com.securitydashboard.rkhunter.domain.ScanWarningEntity;
import com.securitydashboard.rkhunter.service.ScanService;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/scans")
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:5174"})
public class ScanController {
  private final ScanService scanService;

  @PostMapping("/run")
  @ResponseStatus(HttpStatus.ACCEPTED)
  public ScanDto runScan() throws IOException, InterruptedException {
    ScanEntity scan = scanService.runScanNow();
    return toDto(scan);
  }

  @GetMapping
  public List<ScanDto> recentScans() {
    return scanService.recentScans().stream().map(ScanController::toDto).toList();
  }

  @GetMapping("/{scanId}")
  public ScanDetailsDto scanDetails(@PathVariable Long scanId) {
    ScanEntity scan = scanService.getScan(scanId);
    List<ScanWarningEntity> warnings = scanService.getScanWarnings(scanId);
    return new ScanDetailsDto(
        toDto(scan),
        warnings.stream().map(ScanController::toWarningDto).toList()
    );
  }

  private static ScanDto toDto(ScanEntity e) {
    return new ScanDto(
        e.getScanId(),
        e.getStartedAt(),
        e.getFinishedAt(),
        e.getDurationMs(),
        e.getTotalFilesChecked(),
        e.getStatus()
    );
  }

  private static WarningDto toWarningDto(ScanWarningEntity sw) {
    return new WarningDto(
        sw.getWarningType().getCode(),
        sw.getWarningType().getTitle(),
        sw.getWarningType().getSeverity(),
        sw.getOccurrences(),
        sw.getSampleLine()
    );
  }
}

