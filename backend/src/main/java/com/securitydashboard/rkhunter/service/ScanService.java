package com.securitydashboard.rkhunter.service;

import com.securitydashboard.rkhunter.domain.ScanEntity;
import com.securitydashboard.rkhunter.domain.ScanStatus;
import com.securitydashboard.rkhunter.domain.ScanWarningEntity;
import com.securitydashboard.rkhunter.domain.WarningTypeEntity;
import com.securitydashboard.rkhunter.repo.ScanRepository;
import com.securitydashboard.rkhunter.repo.ScanWarningRepository;
import com.securitydashboard.rkhunter.repo.WarningTypeRepository;
import java.io.IOException;
import java.net.InetAddress;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ScanService {
  private final ScanRepository scanRepository;
  private final WarningTypeRepository warningTypeRepository;
  private final ScanWarningRepository scanWarningRepository;

  @Value("${app.rkhunter.command}")
  private String command;

  @Value("${app.rkhunter.cronCommand:#{null}}")
  private String cronCommand;

  @Value("${app.rkhunter.logPath}")
  private String logPath;

  @Value("${app.rkhunter.sudoNonInteractive:true}")
  private boolean sudoNonInteractive;

  /** Manual scan from the UI — uses the interactive command. */
  @Transactional
  public ScanEntity runScanNow() throws IOException, InterruptedException {
    return executeScan(command);
  }

  /** Scheduled/cron scan — uses --cronjob flag for non-interactive operation. */
  @Transactional
  public ScanEntity runCronScan() throws IOException, InterruptedException {
    String cmd = (cronCommand != null && !cronCommand.isBlank()) ? cronCommand : command;
    return executeScan(cmd);
  }

  private ScanEntity executeScan(String scanCommand) throws IOException, InterruptedException {
    ScanEntity scan = new ScanEntity();
    scan.setStartedAt(Instant.now());
    scan.setStatus(ScanStatus.ERROR); // temporary until parse succeeds
    scan.setCommand(scanCommand);
    scan.setHostName(getHostNameBestEffort());
    scan = scanRepository.save(scan);

    RkhunterRunner.ExecResult exec = RkhunterRunner.run(scanCommand, sudoNonInteractive);
    scan.setStartedAt(exec.startedAt());
    scan.setFinishedAt(exec.finishedAt());
    scan.setDurationMs(exec.durationMs());
    scan.setExitCode(exec.exitCode());
    scan.setStdout(exec.stdout());
    scan.setStderr(exec.stderr());

    RkhunterParser.ParsedScan parsed = RkhunterParser.parse(exec.stdout(), exec.stderr());
    scan.setStatus(parsed.status());
    scan.setTotalFilesChecked(parsed.totalFilesChecked());
    scan = scanRepository.save(scan);

    upsertWarnings(scan, parsed.warnings());

    return scan;
  }

  @Transactional(readOnly = true)
  public List<ScanEntity> recentScans() {
    return scanRepository.findTop50ByOrderByStartedAtDesc();
  }

  @Transactional(readOnly = true)
  public ScanEntity getScan(Long scanId) {
    return scanRepository.findById(scanId).orElseThrow();
  }

  @Transactional(readOnly = true)
  public List<ScanWarningEntity> getScanWarnings(Long scanId) {
    return scanWarningRepository.findByScanIdWithType(scanId);
  }

  private void upsertWarnings(ScanEntity scan, List<RkhunterParser.ParsedWarning> warnings) {
    for (RkhunterParser.ParsedWarning w : warnings) {
      WarningTypeEntity wt = warningTypeRepository
          .findByCode(w.code())
          .orElseGet(() -> {
            WarningTypeEntity n = new WarningTypeEntity();
            n.setCode(w.code());
            n.setTitle(w.title());
            n.setSeverity(w.severity());
            return warningTypeRepository.save(n);
          });

      ScanWarningEntity sw = new ScanWarningEntity();
      sw.setScan(scan);
      sw.setWarningType(wt);
      sw.getId().setScanId(scan.getScanId());
      sw.getId().setWarningTypeId(wt.getWarningTypeId());
      sw.setOccurrences(w.occurrences());
      sw.setSampleLine(w.sampleLine());
      scanWarningRepository.save(sw);
    }
  }

  private static String getHostNameBestEffort() {
    try {
      return InetAddress.getLocalHost().getHostName();
    } catch (Exception e) {
      return null;
    }
  }
}
