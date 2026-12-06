package com.securitydashboard.rkhunter.service;

import com.securitydashboard.rkhunter.domain.ScanEntity;
import com.securitydashboard.rkhunter.domain.ScanWarningEntity;
import com.securitydashboard.rkhunter.repo.ScanWarningRepository;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Sends scan report emails using the Linux {@code mail} command (mailutils).
 * No SMTP credentials needed — uses the system's local mail transport agent.
 *
 * <p>Prerequisites on Ubuntu/WSL:
 * <pre>
 *   sudo apt install mailutils
 * </pre>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {
  private final ScanWarningRepository scanWarningRepository;

  public void sendScanReport(ScanEntity scan, String recipientEmail) {
    try {
      List<ScanWarningEntity> warnings = scanWarningRepository.findByScanIdWithType(scan.getScanId());
      String subject = buildSubject(scan);
      String body = buildTextBody(scan, warnings);

      // Use Linux 'mail' command to send
      ProcessBuilder pb = new ProcessBuilder(
          "mail", "-s", subject, recipientEmail
      );
      pb.redirectErrorStream(true);
      Process process = pb.start();

      // Write body to stdin
      try (OutputStream os = process.getOutputStream()) {
        os.write(body.getBytes(StandardCharsets.UTF_8));
        os.flush();
      }

      int exitCode = process.waitFor();
      if (exitCode == 0) {
        log.info("Scan report emailed to {} for scan #{}", recipientEmail, scan.getScanId());
      } else {
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        log.error("mail command failed (exit {}): {}", exitCode, output);
      }
    } catch (Exception e) {
      log.error("Failed to send scan report email to {}: {}", recipientEmail, e.getMessage(), e);
    }
  }

  private String buildSubject(ScanEntity scan) {
    return String.format("[rkhunter] Scan #%d - %s", scan.getScanId(), scan.getStatus());
  }

  private String buildTextBody(ScanEntity scan, List<ScanWarningEntity> warnings) {
    String timestamp = scan.getStartedAt() != null
        ? DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
            .withZone(ZoneId.of("Asia/Kolkata"))
            .format(scan.getStartedAt())
        : "N/A";

    StringBuilder sb = new StringBuilder();
    sb.append("===========================================\n");
    sb.append("  rkhunter Scan Report\n");
    sb.append("===========================================\n\n");

    sb.append(String.format("  Status       : %s\n", scan.getStatus()));
    sb.append(String.format("  Scan ID      : #%d\n", scan.getScanId()));
    sb.append(String.format("  Started At   : %s\n", timestamp));
    sb.append(String.format("  Duration     : %s\n", scan.getDurationMs() != null ? scan.getDurationMs() + " ms" : "N/A"));
    sb.append(String.format("  Host         : %s\n", scan.getHostName() != null ? scan.getHostName() : "N/A"));
    sb.append(String.format("  Files Checked: %s\n", scan.getTotalFilesChecked() != null ? scan.getTotalFilesChecked() : "N/A"));
    sb.append(String.format("  Warnings     : %d\n", warnings.size()));

    sb.append("\n-------------------------------------------\n");

    if (!warnings.isEmpty()) {
      sb.append("\n  WARNINGS DETECTED:\n\n");
      sb.append(String.format("  %-12s %-30s %-10s %s\n", "SEVERITY", "CODE", "COUNT", "TITLE"));
      sb.append(String.format("  %-12s %-30s %-10s %s\n", "--------", "----", "-----", "-----"));
      for (ScanWarningEntity w : warnings) {
        String sevLabel = severityLabel(w.getWarningType().getSeverity());
        sb.append(String.format("  %-12s %-30s %-10s %s\n",
            sevLabel,
            w.getWarningType().getCode(),
            w.getOccurrences() + "x",
            w.getWarningType().getTitle()));
      }
    } else {
      sb.append("\n  No warnings detected - system is clean.\n");
    }

    sb.append("\n-------------------------------------------\n");
    sb.append("  Sent by rkhunter Security Dashboard\n");
    sb.append("===========================================\n");
    return sb.toString();
  }

  private String severityLabel(int severity) {
    return switch (severity) {
      case 5 -> "CRITICAL";
      case 4 -> "HIGH";
      case 3 -> "MEDIUM";
      case 2 -> "LOW";
      default -> "INFO";
    };
  }
}
